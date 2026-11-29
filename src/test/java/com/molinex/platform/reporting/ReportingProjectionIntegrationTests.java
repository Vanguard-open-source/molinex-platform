package com.molinex.platform.reporting;

import com.molinex.platform.reporting.application.queryservices.ReportingQueryService;
import com.molinex.platform.reporting.domain.model.projections.MetricProjection;
import com.molinex.platform.reporting.domain.model.queries.GetOperationalSummaryQuery;
import com.molinex.platform.reporting.domain.model.valueobjects.MetricName;
import com.molinex.platform.reporting.domain.model.valueobjects.MetricValue;
import com.molinex.platform.reporting.domain.model.valueobjects.ReportCategory;
import com.molinex.platform.reporting.domain.repositories.ReportingProjectionRepository;
import com.molinex.platform.shared.application.tenancy.MillScope;
import com.molinex.platform.shared.MillScopedIntegrationTest;
import com.molinex.platform.shared.SecurityTestRequests;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:reporting-projections;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.open-in-view=false"
})
class ReportingProjectionIntegrationTests extends MillScopedIntegrationTest {
    @Autowired ReportingProjectionRepository projections;
    @Autowired ReportingQueryService queries;
    @Autowired MillScope mills;

    @Test
    void repeatedProjectionCountsOnceAndIsVisibleOnlyToItsMill() {
        var measuredAt = Instant.parse("2026-11-28T18:10:00Z");
        var day = LocalDate.parse("2026-11-28");
        var query = new GetOperationalSummaryQuery(day, day);
        var projection = new MetricProjection(null, "production.records", 1L, ReportCategory.PRODUCTION,
                new MetricValue(new MetricName("processed-weight"), BigDecimal.valueOf(900), "kg", measuredAt),
                measuredAt, Map.of("aggregation", "SUM"));

        assertTrue(queries.handle(query).metrics().isEmpty());
        projections.upsert(projection);
        projections.upsert(projection);

        var metrics = queries.handle(query).metrics();
        assertEquals(1, metrics.size());
        assertEquals(0, BigDecimal.valueOf(900).compareTo(metrics.getFirst().value()));
        assertEquals("kg", metrics.getFirst().unit());
        mills.run(fixtureMillId() + 1, () -> assertTrue(queries.handle(query).metrics().isEmpty()));
    }
}
