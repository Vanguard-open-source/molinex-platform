package com.molinex.platform.production;

import com.molinex.platform.production.domain.model.aggregates.ProductionBatch;
import com.molinex.platform.production.domain.model.aggregates.ProductionRecord;
import com.molinex.platform.production.domain.model.aggregates.RawMaterialReception;
import com.molinex.platform.production.domain.model.valueobjects.BatchCode;
import com.molinex.platform.production.domain.model.valueobjects.BatchRegistrationDateTime;
import com.molinex.platform.production.domain.model.valueobjects.MaterialOrigin;
import com.molinex.platform.production.domain.model.valueobjects.ProductionDetails;
import com.molinex.platform.production.domain.model.valueobjects.ProductionStatus;
import com.molinex.platform.production.domain.model.valueobjects.Supplier;
import com.molinex.platform.production.domain.repositories.ProductionBatchRepository;
import com.molinex.platform.production.domain.repositories.ProductionRecordRepository;
import com.molinex.platform.production.domain.repositories.RawMaterialReceptionRepository;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.MeasurementUnit;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.Weight;
import com.molinex.platform.shared.SecurityTestRequests;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.auditing.AuditingHandler;
import org.springframework.data.auditing.CurrentDateTimeProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:production-persistence-auditing;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false", "spring.jpa.open-in-view=false"
})
class ProductionPersistenceAuditingIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    private static final Instant BUSINESS_TIME = Instant.parse("2026-11-20T10:00:00Z");
    private static final Instant CREATED_AT = Instant.parse("2026-11-27T10:00:00Z");
    private static final Instant UPDATED_AT = CREATED_AT.plusSeconds(3600);

    @Autowired RawMaterialReceptionRepository receptions;
    @Autowired ProductionBatchRepository batches;
    @Autowired ProductionRecordRepository records;
    @Autowired TransactionTemplate transactions;
    @Autowired JdbcTemplate jdbc;
    @Autowired AuditingHandler auditing;

    private final AtomicReference<Instant> auditTime = new AtomicReference<>(CREATED_AT);

    @BeforeEach
    void useControlledAuditTime() {
        auditing.setDateTimeProvider(() -> Optional.of(auditTime.get()));
    }

    @AfterEach
    void restoreSystemAuditTime() {
        auditing.setDateTimeProvider(CurrentDateTimeProvider.INSTANCE);
    }

    @Test
    void allProductionInsertsReceiveTechnicalDatesSeparatelyFromBusinessDates() {
        var flow = createFlow();
        var expected = new AuditDates(CREATED_AT, CREATED_AT);

        assertEquals(expected, receptionDates(flow.reception()));
        assertEquals(expected, dates("production_batches", flow.batch().id().value()));
        assertEquals(expected, recordDates(flow.record()));
        assertEquals(BUSINESS_TIME, receptions.findById(flow.reception().getId()).orElseThrow().getReceivedAt());
        assertEquals(BUSINESS_TIME, batches.findById(flow.batch().id()).orElseThrow().registeredAt().value());
        assertEquals(BUSINESS_TIME, records.findById(flow.record().id()).orElseThrow().recordedAt());
    }

    @Test
    void aProductionCorrectionChangesOnlyItsModificationDate() {
        var flow = createFlow();
        auditTime.set(UPDATED_AT);
        var record = records.findById(flow.record().id()).orElseThrow();
        record.updateDetails(record.batchId(), details("125"));
        records.save(record);

        assertEquals(new AuditDates(CREATED_AT, UPDATED_AT), recordDates(record));
        assertEquals(new AuditDates(CREATED_AT, CREATED_AT), receptionDates(flow.reception()));
        assertEquals(new AuditDates(CREATED_AT, CREATED_AT), dates("production_batches", flow.batch().id().value()));
        var loaded = records.findById(record.id()).orElseThrow();
        assertEquals(0, new BigDecimal("125").compareTo(loaded.details().processedWeight().value()));
        assertEquals(BUSINESS_TIME, loaded.recordedAt());
    }

    @Test
    void savingAReconstructedReceptionPreservesCreationAndAuditsActualChanges() {
        var original = receptions.save(reception());
        var loaded = receptions.findById(original.getId()).orElseThrow();
        auditTime.set(UPDATED_AT);
        receptions.save(loaded);
        assertEquals(new AuditDates(CREATED_AT, CREATED_AT), receptionDates(loaded));

        var corrected = new RawMaterialReception(loaded.getId(), loaded.getReceivedAt(),
                new Supplier("Agro Sur"), loaded.getOrigin(), loaded.getQuantity());
        receptions.save(corrected);

        assertEquals(new AuditDates(CREATED_AT, UPDATED_AT), receptionDates(corrected));
        var persisted = receptions.findById(original.getId()).orElseThrow();
        assertEquals("Agro Sur", persisted.getSupplier().name());
        assertEquals(BUSINESS_TIME, persisted.getReceivedAt());
    }

    @Test
    void aRolledBackCorrectionRestoresBothBusinessDataAndAuditDates() {
        var flow = createFlow();
        auditTime.set(UPDATED_AT);
        transactions.executeWithoutResult(status -> {
            var record = records.findById(flow.record().id()).orElseThrow();
            record.updateDetails(record.batchId(), details("150"));
            records.save(record);
            assertEquals(new AuditDates(CREATED_AT, UPDATED_AT), recordDates(record));
            status.setRollbackOnly();
        });

        assertEquals(new AuditDates(CREATED_AT, CREATED_AT), recordDates(flow.record()));
        var persisted = records.findById(flow.record().id()).orElseThrow();
        assertEquals(0, new BigDecimal("100").compareTo(persisted.details().processedWeight().value()));
    }

    private Flow createFlow() {
        return transactions.execute(status -> {
            var reception = receptions.save(reception());
            var batch = batches.save(ProductionBatch.register(new BatchCode("AUD-" + UUID.randomUUID()),
                    reception.getId(), new BatchRegistrationDateTime(BUSINESS_TIME)));
            var record = records.save(new ProductionRecord(null, batch.id(), details("100"), BUSINESS_TIME));
            return new Flow(reception, batch, record);
        });
    }

    private RawMaterialReception reception() {
        return new RawMaterialReception(null, BUSINESS_TIME, new Supplier("Agro Norte"),
                new MaterialOrigin("Piura"), new Weight(new BigDecimal("200"), MeasurementUnit.KILOGRAM));
    }

    private ProductionDetails details(String weight) {
        return new ProductionDetails("Husking", new Weight(new BigDecimal(weight), MeasurementUnit.KILOGRAM),
                BUSINESS_TIME, BUSINESS_TIME.plusSeconds(60), ProductionStatus.COMPLETED);
    }

    private AuditDates receptionDates(RawMaterialReception reception) {
        return dates("raw_material_receptions", reception.getId().value());
    }

    private AuditDates recordDates(ProductionRecord record) {
        return dates("production_records", record.id().value());
    }

    private AuditDates dates(String table, Long id) {
        // Table names are private, fixed test inputs; only the generated identity is parameterized.
        return jdbc.queryForObject("select created_at,updated_at from " + table + " where id=?",
                (row, index) -> new AuditDates(row.getTimestamp("created_at").toInstant(),
                        row.getTimestamp("updated_at").toInstant()), id);
    }

    private record AuditDates(Instant createdAt, Instant updatedAt) {}
    private record Flow(RawMaterialReception reception, ProductionBatch batch, ProductionRecord record) {}
}
