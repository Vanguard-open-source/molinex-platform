package com.molinex.platform.shared;

import com.molinex.platform.production.domain.model.aggregates.RawMaterialReception;
import com.molinex.platform.production.domain.model.valueobjects.MaterialOrigin;
import com.molinex.platform.production.domain.model.valueobjects.Supplier;
import com.molinex.platform.production.domain.repositories.RawMaterialReceptionRepository;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.MeasurementUnit;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.Weight;
import com.molinex.platform.shared.application.tenancy.MillScope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.math.BigDecimal;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:mill-persistence-isolation;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false", "spring.jpa.open-in-view=false"
})
class MillPersistenceIsolationIntegrationTests {
    @Autowired MillScope mills;
    @Autowired RawMaterialReceptionRepository receptions;
    @Autowired org.springframework.transaction.support.TransactionTemplate transactions;

    @Test void anActiveTransactionCannotSwitchItsMillScope() {
        mills.run(101, () -> transactions.executeWithoutResult(status -> {
            assertThrows(IllegalStateException.class, () -> mills.run(202, () -> fail("Foreign scope must not execute")));
            assertEquals(101L, com.molinex.platform.shared.infrastructure.tenancy.MillContext.current().orElseThrow());
            mills.run(101, () -> assertEquals(101L, com.molinex.platform.shared.infrastructure.tenancy.MillContext.current().orElseThrow()));
        }));
        assertTrue(com.molinex.platform.shared.infrastructure.tenancy.MillContext.current().isEmpty());
    }

    @Test void discriminatorProtectsIdLookupsExistenceChecksAndCollections() {
        var created = mills.call(101, () -> receptions.save(new RawMaterialReception(null,
                Instant.parse("2026-11-27T10:00:00Z"), new Supplier("Agro Norte"), new MaterialOrigin("Piura"),
                new Weight(new BigDecimal("100"), MeasurementUnit.KILOGRAM))));
        mills.run(202, () -> {
            assertTrue(receptions.findById(created.getId()).isEmpty());
            assertFalse(receptions.existsById(created.getId()));
            assertTrue(receptions.findAll().isEmpty());
        });
        mills.run(101, () -> assertTrue(receptions.findById(created.getId()).isPresent()));
        var missingScope = assertThrows(org.springframework.dao.InvalidDataAccessApiUsageException.class, () -> receptions.save(new RawMaterialReception(null,
                Instant.now(), new Supplier("Agro Sur"), new MaterialOrigin("Piura"),
                new Weight(BigDecimal.ONE, MeasurementUnit.KILOGRAM))));
        assertInstanceOf(IllegalStateException.class, missingScope.getCause());
    }
}
