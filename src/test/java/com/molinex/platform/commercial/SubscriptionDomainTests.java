package com.molinex.platform.commercial;

import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.events.*;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.infrastructure.catalog.ConfiguredSubscriptionPlanRepository;
import com.molinex.platform.commercial.infrastructure.configuration.PlanCatalogProperties;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SubscriptionDomainTests {
    private static final Instant NOW = Instant.parse("2026-11-27T10:00:00Z");
    private static final ExternalSubscriptionReference REFERENCE = new ExternalSubscriptionReference("sub_test_fixture");
    private static final SubscriptionPeriod PERIOD = new SubscriptionPeriod(NOW, NOW.plusSeconds(86400));

    @Test void pricesPreserveExactCurrencyUnitsAndFitThePersistenceColumn() {
        assertEquals(new BigDecimal("49.90"), price("49.9", " pen ").amount());
        assertEquals("PEN", price("49.9", " pen ").currency());
        assertEquals(new BigDecimal("200"), price("200", "JPY").amount());
        for (String invalid : List.of("0", "-1", "0.001", "1000000000000000"))
            assertThrows(IllegalArgumentException.class, () -> price(invalid, "PEN"));
        assertThrows(IllegalArgumentException.class, () -> price("1.1", "JPY"));
        assertThrows(IllegalArgumentException.class, () -> price("10", "NOT"));
        assertThrows(IllegalArgumentException.class, () -> new PlanPrice(BigDecimal.ONE, "PEN", null));
    }

    @Test void contractsCopyFeaturesAndDoNotDependOnLaterCatalogConfigurationChanges() {
        var source = EnumSet.of(PlanFeature.PRODUCTION_RECORDS);
        var contract = new PlanContract(PlanCode.BASIC, price("49.90", "PEN"), source);
        source.clear();
        assertEquals(Set.of(PlanFeature.PRODUCTION_RECORDS), contract.features());
        assertThrows(UnsupportedOperationException.class, () -> contract.features().clear());
        var config = new PlanCatalogProperties();
        var configured = new PlanCatalogProperties.PriceConfiguration();
        configured.setAmount(new BigDecimal("49.90")); configured.setCurrency("PEN"); configured.setBillingPeriod(BillingPeriod.MONTHLY);
        config.getPrices().put(PlanCode.BASIC, configured);
        var catalog = new ConfiguredSubscriptionPlanRepository(config);
        configured.setAmount(new BigDecimal("100"));
        assertEquals(contract.price(), catalog.findByCode(PlanCode.BASIC).orElseThrow().price().orElseThrow());
    }

    @Test void catalogWithoutConfiguredPricesRequiresQuotationAndIncludesCumulativeBusinessFeatures() {
        var catalog = new ConfiguredSubscriptionPlanRepository(new PlanCatalogProperties());
        assertEquals(List.of(PlanCode.BASIC, PlanCode.PROFESSIONAL, PlanCode.ENTERPRISE), catalog.findAll().stream().map(p -> p.code()).toList());
        assertTrue(catalog.findAll().stream().allMatch(p -> p.price().isEmpty()));
        var basic = catalog.findByCode(PlanCode.BASIC).orElseThrow().features();
        var professional = catalog.findByCode(PlanCode.PROFESSIONAL).orElseThrow().features();
        var enterprise = catalog.findByCode(PlanCode.ENTERPRISE).orElseThrow().features();
        assertEquals(3, basic.size()); assertEquals(6, professional.size()); assertEquals(9, enterprise.size());
        assertTrue(professional.containsAll(basic)); assertTrue(enterprise.containsAll(professional));
        assertFalse(basic.contains(PlanFeature.ADVANCED_REPORTS));
    }

    @Test void partiallyConfiguredPricesFailInsteadOfSilentlyPublishingAQuotationOrInventedPrice() {
        var config = new PlanCatalogProperties();
        var incomplete = new PlanCatalogProperties.PriceConfiguration();
        incomplete.setAmount(new BigDecimal("10"));
        config.getPrices().put(PlanCode.BASIC, incomplete);
        assertThrows(IllegalArgumentException.class, () -> new ConfiguredSubscriptionPlanRepository(config));
    }

    @Test void newSubscriptionHasNoPaidAccessAndCreationNeedsItsGeneratedIdentity() {
        var subscription = pending();
        assertEquals(SubscriptionStatus.PENDING_PAYMENT, subscription.getStatus());
        assertTrue(subscription.getStatus().reservesCurrentSlot());
        assertFalse(subscription.grantsAccessAt(NOW));
        assertTrue(subscription.domainEvents().isEmpty());
        assertThrows(IllegalStateException.class, subscription::onCreated);
        subscription.assignId(new SubscriptionId(1L)); subscription.onCreated();
        var event = (SubscriptionRequested) subscription.domainEvents().iterator().next();
        assertEquals(1L, event.subscriptionId()); assertEquals(2L, event.millId());
        assertThrows(IllegalArgumentException.class, () -> subscription.assignId(new SubscriptionId(3L)));
    }

    @Test void confirmedPeriodGivesAccessOnlyInsideItsBoundariesAndDuplicateConfirmationIsIdempotent() {
        var subscription = identified();
        subscription.activate(REFERENCE, PERIOD, NOW);
        assertTrue(subscription.grantsAccessAt(NOW));
        assertFalse(subscription.grantsAccessAt(NOW.minusSeconds(1)));
        assertFalse(subscription.grantsAccessAt(PERIOD.end()));
        subscription.activate(REFERENCE, PERIOD, NOW.plusSeconds(1));
        assertEquals(1, subscription.domainEvents().size());
        assertInstanceOf(SubscriptionStatusChanged.class, subscription.domainEvents().iterator().next());
        assertEquals(NOW, subscription.getActivatedAt());
    }

    @Test void delinquencyRemovesAccessAndOnlyAValidConfirmedPeriodRestoresIt() {
        var subscription = identified(); subscription.activate(REFERENCE, PERIOD, NOW);
        subscription.markPastDue(NOW.plusSeconds(5)); subscription.markPastDue(NOW.plusSeconds(6));
        assertFalse(subscription.grantsAccessAt(NOW.plusSeconds(7)));
        assertThrows(IllegalArgumentException.class, () -> subscription.activate(
                new ExternalSubscriptionReference("sub_other"), PERIOD, NOW.plusSeconds(8)));
        assertThrows(IllegalArgumentException.class, () -> subscription.activate(REFERENCE,
                new SubscriptionPeriod(NOW, NOW.plusSeconds(50)), NOW.plusSeconds(9)));
        var renewed = new SubscriptionPeriod(NOW.plusSeconds(86400), NOW.plusSeconds(172800));
        subscription.activate(REFERENCE, renewed, renewed.start());
        assertEquals(SubscriptionStatus.ACTIVE, subscription.getStatus());
        assertTrue(subscription.grantsAccessAt(renewed.start())); assertEquals(NOW, subscription.getActivatedAt());
    }

    @Test void canceledPendingSubscriptionsReleaseTheirSlotAndCannotBeReactivated() {
        var subscription = identified(); subscription.cancelPending(NOW.plusSeconds(1));
        assertFalse(subscription.getStatus().reservesCurrentSlot());
        assertEquals(NOW.plusSeconds(1), subscription.getEndedAt());
        assertThrows(IllegalStateException.class, () -> subscription.activate(REFERENCE, PERIOD, NOW.plusSeconds(2)));
        assertThrows(IllegalStateException.class, () -> identified().markPastDue(NOW));
        var active = identified(); active.activate(REFERENCE, PERIOD, NOW);
        assertThrows(IllegalStateException.class, () -> active.cancelPending(NOW.plusSeconds(1)));
        active.endConfirmed(SubscriptionStatus.EXPIRED, PERIOD.end());
        active.endConfirmed(SubscriptionStatus.EXPIRED, PERIOD.end());
        assertFalse(active.grantsAccessAt(PERIOD.end()));
        assertThrows(IllegalStateException.class, () -> active.endConfirmed(SubscriptionStatus.CANCELED, PERIOD.end()));
    }

    @Test void incoherentHydrationAndInvalidEventTimesAreRejected() {
        var contract = pending().getContract();
        assertThrows(IllegalArgumentException.class, () -> new Subscription(new SubscriptionId(1L), new SubscribedMillId(2L), contract,
                NOW, SubscriptionStatus.ACTIVE, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Subscription(new SubscriptionId(1L), new SubscribedMillId(2L), contract,
                NOW, SubscriptionStatus.CANCELED, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Subscription(null, new SubscribedMillId(2L), contract,
                NOW, SubscriptionStatus.ACTIVE, REFERENCE, PERIOD, NOW, null));
        assertThrows(IllegalArgumentException.class, () -> identified().cancelPending(NOW.minusSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> identified().activate(REFERENCE, PERIOD, PERIOD.end()));
        var subscription = identified(); subscription.activate(REFERENCE, PERIOD, NOW.plusSeconds(10));
        assertThrows(IllegalArgumentException.class, () -> subscription.markPastDue(NOW.plusSeconds(1)));
    }

    @Test void cancellationSchedulePreservesOnlyThePurchasedFeaturesAndPaidPeriod() {
        var subscription=identified();subscription.activate(REFERENCE,PERIOD,NOW);
        subscription.confirmCancellationSchedule(PERIOD.end(),NOW.plusSeconds(1));
        subscription.confirmCancellationSchedule(PERIOD.end(),NOW.plusSeconds(2));
        assertTrue(subscription.isCancellationScheduled());
        assertTrue(subscription.grantsFeatureAt(PlanFeature.PRODUCTION_RECORDS,PERIOD.end().minusNanos(1)));
        assertFalse(subscription.grantsFeatureAt(PlanFeature.ADVANCED_REPORTS,NOW.plusSeconds(3)));
        assertFalse(subscription.grantsFeatureAt(PlanFeature.PRODUCTION_RECORDS,PERIOD.end()));
        assertEquals(2,subscription.domainEvents().size());
        subscription.endConfirmed(SubscriptionStatus.CANCELED,PERIOD.end());
        assertFalse(subscription.isCancellationScheduled());
        assertFalse(subscription.grantsAccessAt(PERIOD.end()));
    }
    @Test void scheduleHydrationIsSilentAndUnpaidSchedulesAreInvalid() {
        var loaded=new Subscription(new SubscriptionId(1L),new SubscribedMillId(2L),pending().getContract(),NOW,
                SubscriptionStatus.ACTIVE,REFERENCE,PERIOD,NOW,null,PERIOD.end());
        assertTrue(loaded.isCancellationScheduled());assertTrue(loaded.domainEvents().isEmpty());
        assertThrows(IllegalArgumentException.class,()->new Subscription(new SubscriptionId(1L),new SubscribedMillId(2L),
                pending().getContract(),NOW,SubscriptionStatus.PENDING_PAYMENT,null,null,null,null,PERIOD.end()));
        assertThrows(IllegalStateException.class,()->identified().confirmCancellationSchedule(PERIOD.end(),NOW));
    }

    private PlanPrice price(String amount, String currency) { return new PlanPrice(new BigDecimal(amount), currency, BillingPeriod.MONTHLY); }
    private Subscription pending() { return Subscription.request(new SubscribedMillId(2L), new PlanContract(PlanCode.BASIC,
            price("49.90", "PEN"), Set.of(PlanFeature.PRODUCTION_RECORDS)), NOW); }
    private Subscription identified() { var value = pending(); value.assignId(new SubscriptionId(1L)); return value; }
}
