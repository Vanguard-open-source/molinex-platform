package com.molinex.platform.production;

import com.molinex.platform.production.domain.model.aggregates.ProductionBatch;
import com.molinex.platform.production.domain.model.aggregates.ProductionRecord;
import com.molinex.platform.production.domain.model.aggregates.RawMaterialReception;
import com.molinex.platform.production.domain.model.events.ProductionBatchRegistered;
import com.molinex.platform.production.domain.model.events.ProductionInformationRecorded;
import com.molinex.platform.production.domain.model.events.ProductionInformationUpdated;
import com.molinex.platform.production.domain.model.events.RawMaterialReceptionRecorded;
import com.molinex.platform.production.domain.model.valueobjects.*;
import com.molinex.platform.production.domain.repositories.*;
import com.molinex.platform.production.interfaces.events.ProductionInformationRecordedIntegrationEvent;
import com.molinex.platform.production.interfaces.events.ProductionInformationUpdatedIntegrationEvent;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.MeasurementUnit;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.Weight;
import com.molinex.platform.shared.SecurityTestRequests;
import com.molinex.platform.shared.interfaces.events.PublishedMetricEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.support.TransactionTemplate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:production-domain-events;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false", "spring.jpa.open-in-view=false"
})
@RecordApplicationEvents
class ProductionDomainEventsIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    private static final Instant TIME = Instant.parse("2026-11-27T10:00:00Z");
    @Autowired RawMaterialReceptionRepository receptions;
    @Autowired ProductionBatchRepository batches;
    @Autowired ProductionRecordRepository records;
    @Autowired TransactionTemplate transactions;
    @Autowired ApplicationEvents events;
    @Autowired JdbcTemplate jdbc;
    @Autowired com.molinex.platform.reporting.application.projectionservices.ReportingProjectionService projections;

    @Test
    void repositoriesPublishCreationEventsWithGeneratedIdsAndClearTheOriginalAggregates() {
        var flow = transactions.execute(status -> createFlow());
        assertNotNull(flow);
        assertEquals(1, events.stream(RawMaterialReceptionRecorded.class).count());
        assertEquals(1, events.stream(ProductionBatchRegistered.class).count());
        assertEquals(1, events.stream(ProductionInformationRecorded.class).count());
        assertEquals(flow.record().id().value(), events.stream(ProductionInformationRecorded.class).findFirst().orElseThrow().id());
        assertEquals(flow.batch().id(), events.stream(ProductionBatchRegistered.class).findFirst().orElseThrow().batchId());
        assertEquals(flow.reception().getId().value(), events.stream(RawMaterialReceptionRecorded.class).findFirst().orElseThrow().id());
        assertTrue(flow.reception().domainEvents().isEmpty());
        assertTrue(flow.batch().domainEvents().isEmpty());
        assertTrue(flow.record().domainEvents().isEmpty());
        assertEquals(1, events.stream(ProductionInformationRecordedIntegrationEvent.class).count());
        assertEquals(2, publishedMetrics(flow.record()).count());
        assertEquals(0, projectedWeight(flow.record()).compareTo(new BigDecimal("100")));
    }

    @Test
    void loadingAndSavingUnchangedAggregatesDoesNotReplayCreationEvents() {
        var flow = transactions.execute(status -> createFlow());
        assertNotNull(flow);
        var loadedReception = receptions.findById(flow.reception().getId()).orElseThrow();
        var loadedBatch = batches.findById(flow.batch().id()).orElseThrow();
        var loadedRecord = records.findById(flow.record().id()).orElseThrow();
        assertTrue(loadedReception.domainEvents().isEmpty());
        assertTrue(loadedBatch.domainEvents().isEmpty());
        assertTrue(loadedRecord.domainEvents().isEmpty());
        receptions.save(loadedReception);
        records.save(loadedRecord);
        assertEquals(1, events.stream(RawMaterialReceptionRecorded.class).count());
        assertEquals(1, events.stream(ProductionBatchRegistered.class).count());
        assertEquals(1, events.stream(ProductionInformationRecorded.class).count());
        assertEquals(0, events.stream(ProductionInformationUpdated.class).count());
    }

    @Test
    void theAggregateRegistersAnUpdateAndItsRepositoryPublishesItAfterSaving() {
        var flow = transactions.execute(status -> createFlow());
        assertNotNull(flow);
        var record = records.findById(flow.record().id()).orElseThrow();
        record.updateDetails(record.batchId(), details("125"));
        assertEquals(1, record.domainEvents().size());
        assertInstanceOf(ProductionInformationUpdated.class, record.domainEvents().iterator().next());
        assertSame(record, records.save(record));
        assertTrue(record.domainEvents().isEmpty());
        assertEquals(1, events.stream(ProductionInformationUpdated.class).count());
        assertEquals(1, events.stream(ProductionInformationUpdatedIntegrationEvent.class).count());
        assertEquals(0, records.findById(record.id()).orElseThrow().details().processedWeight().value().compareTo(new BigDecimal("125")));
        var snapshots = publishedMetrics(record).filter(event -> event.metricName().equals("processed-weight")).toList();
        assertTrue(snapshots.stream().anyMatch(event -> event.metricValue().compareTo(new BigDecimal("125")) == 0),
                () -> "Updated snapshot missing: " + snapshots);
        assertEquals(0, projectedWeight(record).compareTo(new BigDecimal("125")),
                () -> "Snapshots: " + snapshots + "; stored projection: " + jdbc.queryForMap(
                        "select metric_value,last_event_at from metric_projections where source_context=? and source_aggregate_id=? and metric_name=?",
                        "production.records", record.id().value(), "processed-weight"));
        assertThrows(IllegalArgumentException.class, () -> record.assignId(new ProductionRecordId(record.id().value() + 1)));
    }

    @Test
    void rolledBackCreationProducesNoIntegrationNotificationOrReportingProjection() {
        var flow = transactions.execute(status -> {
            var created = createFlow();
            status.setRollbackOnly();
            return created;
        });
        assertNotNull(flow);
        assertTrue(records.findById(flow.record().id()).isEmpty());
        assertTrue(batches.findById(flow.batch().id()).isEmpty());
        assertTrue(receptions.findById(flow.reception().getId()).isEmpty());
        // Domain events are published within the transaction; consumers must honor its outcome.
        assertEquals(1, events.stream(ProductionInformationRecorded.class).count());
        assertEquals(0, events.stream(ProductionInformationRecordedIntegrationEvent.class).count());
        assertEquals(0, publishedMetrics(flow.record()).count());
        assertEquals(0, projectionCount(flow.record()));
    }

    @Test
    void rapidCommittedUpdatesKeepTheReportingProjectionCurrent() {
        var flow = transactions.execute(status -> createFlow());
        assertNotNull(flow);
        var record = records.findById(flow.record().id()).orElseThrow();
        for (int i = 1; i <= 30; i++) {
            var expected = BigDecimal.valueOf(100 + i);
            record.updateDetails(record.batchId(), details(expected.toPlainString()));
            records.save(record);
            assertEquals(0, projectedWeight(record).compareTo(expected),
                    () -> "Snapshots: " + publishedMetrics(record).filter(event -> event.metricName().equals("processed-weight")).toList()
                            + "; stored: " + jdbc.queryForMap("select metric_value,last_event_at from metric_projections where source_context=? and source_aggregate_id=? and metric_name=?",
                            "production.records", record.id().value(), "processed-weight"));
        }
    }

    @Test
    void rolledBackUpdateKeepsThePersistedWeightAndDoesNotNotifyConsumers() {
        var flow = transactions.execute(status -> createFlow());
        assertNotNull(flow);
        transactions.executeWithoutResult(status -> {
            var record = records.findById(flow.record().id()).orElseThrow();
            record.updateDetails(record.batchId(), details("150"));
            records.save(record);
            status.setRollbackOnly();
        });
        assertEquals(0, records.findById(flow.record().id()).orElseThrow()
                .details().processedWeight().value().compareTo(new BigDecimal("100")));
        assertEquals(1, events.stream(ProductionInformationUpdated.class).count());
        assertEquals(0, events.stream(ProductionInformationUpdatedIntegrationEvent.class).count());
        assertEquals(2, publishedMetrics(flow.record()).count());
        assertEquals(0, projectedWeight(flow.record()).compareTo(new BigDecimal("100")));
    }

    @Test
    void aFailedDatabaseInsertDoesNotAssignAnIdentityOrPublishABatchEvent() {
        var reception = receptions.save(reception());
        String code = "EVT-" + UUID.randomUUID();
        var original = batches.save(ProductionBatch.register(new BatchCode(code), reception.getId(),
                new BatchRegistrationDateTime(TIME)));
        var duplicate = ProductionBatch.register(new BatchCode(code), reception.getId(),
                new BatchRegistrationDateTime(TIME));
        assertThrows(DataIntegrityViolationException.class, () -> batches.save(duplicate));
        assertNull(duplicate.id());
        assertTrue(duplicate.domainEvents().isEmpty());
        assertEquals(1, events.stream(ProductionBatchRegistered.class).count());
        assertTrue(batches.findById(original.id()).isPresent());
    }

    private Flow createFlow() {
        var reception = reception();
        assertSame(reception, receptions.save(reception));
        var batch = ProductionBatch.register(new BatchCode("EVT-" + UUID.randomUUID()),
                reception.getId(), new BatchRegistrationDateTime(TIME));
        assertSame(batch, batches.save(batch));
        var record = new ProductionRecord(null, batch.id(), details("100"), TIME);
        assertSame(record, records.save(record));
        return new Flow(reception, batch, record);
    }

    @Test
    void equalTimestampCorrectionsAreAppliedWhileIdenticalDuplicatesAndOlderSnapshotsAreIgnored() {
        var time = Instant.parse("2026-11-27T12:00:00.000000900Z");
        projections.handle(precisionEvent("100", time));
        projections.handle(precisionEvent("125", time));
        String where = " from metric_projections where source_context='precision-fixture' and source_aggregate_id=1";
        assertEquals(0, jdbc.queryForObject("select metric_value" + where, BigDecimal.class).compareTo(new BigDecimal("125")));
        long version = jdbc.queryForObject("select version" + where, Long.class);
        projections.handle(precisionEvent("125.0000", time));
        projections.handle(precisionEvent("150", time.minusSeconds(1)));
        assertEquals(version, jdbc.queryForObject("select version" + where, Long.class));
        assertEquals(1, jdbc.queryForObject("select count(*)" + where, Integer.class));
        assertEquals(0, jdbc.queryForObject("select metric_value" + where, BigDecimal.class).compareTo(new BigDecimal("125")));
    }

    private PublishedMetricEvent precisionEvent(String value, Instant publishedAt) {
        return new PublishedMetricEvent("precision-fixture", 1L, "PRODUCTION", "processed-weight",
                new BigDecimal(value), "kg", TIME, publishedAt, 2, java.util.Map.of("aggregation", "SUM"), fixtureMillId());
    }
    private RawMaterialReception reception() {
        return new RawMaterialReception(null, TIME, new Supplier("Agro Norte"),
                new MaterialOrigin("Piura"), new Weight(new BigDecimal("200"), MeasurementUnit.KILOGRAM));
    }
    private ProductionDetails details(String weight) {
        return new ProductionDetails("Husking", new Weight(new BigDecimal(weight), MeasurementUnit.KILOGRAM),
                TIME, TIME.plusSeconds(60), ProductionStatus.COMPLETED);
    }
    private java.util.stream.Stream<PublishedMetricEvent> publishedMetrics(ProductionRecord record) {
        return events.stream(PublishedMetricEvent.class).filter(event ->
                event.sourceContext().equals("production.records") && event.sourceAggregateId().equals(record.id().value()));
    }
    private int projectionCount(ProductionRecord record) {
        return jdbc.queryForObject("select count(*) from metric_projections where source_context=? and source_aggregate_id=?",
                Integer.class, "production.records", record.id().value());
    }
    private BigDecimal projectedWeight(ProductionRecord record) {
        return jdbc.queryForObject("select metric_value from metric_projections where source_context=? and source_aggregate_id=? and metric_name=?",
                BigDecimal.class, "production.records", record.id().value(), "processed-weight");
    }
    private record Flow(RawMaterialReception reception, ProductionBatch batch, ProductionRecord record) {}
}

