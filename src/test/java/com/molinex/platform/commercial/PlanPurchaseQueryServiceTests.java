package com.molinex.platform.commercial;
import com.molinex.platform.commercial.application.internal.queryservices.PlanPurchaseQueryServiceImpl;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import com.molinex.platform.commercial.domain.model.queries.GetPlanPurchaseQuery;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.PlanPurchaseRepository;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class PlanPurchaseQueryServiceTests {
 @Test void invalidRecoveryTokenDoesNotReadRepository(){var repo=mock(PlanPurchaseRepository.class);var service=new PlanPurchaseQueryServiceImpl(repo);assertTrue(service.handle(new GetPlanPurchaseQuery(UUID.randomUUID(),"short")).isEmpty());verifyNoInteractions(repo);}
 @Test void anotherRecoveryTokenCannotReadPurchase(){var repo=mock(PlanPurchaseRepository.class);var p=purchase();when(repo.find(p.getId())).thenReturn(Optional.of(p));assertTrue(new PlanPurchaseQueryServiceImpl(repo).handle(new GetPlanPurchaseQuery(p.getId(),"b".repeat(43))).isEmpty());}
 @Test void correctRecoveryTokenReadsOnlyItsPurchase(){var repo=mock(PlanPurchaseRepository.class);var p=purchase();when(repo.find(p.getId())).thenReturn(Optional.of(p));assertSame(p,new PlanPurchaseQueryServiceImpl(repo).handle(new GetPlanPurchaseQuery(p.getId(),"a".repeat(43))).orElseThrow());verify(repo).find(p.getId());}
 private PlanPurchase purchase(){return new PlanPurchase(UUID.randomUUID(),"buyer@example.test",new PurchaseRecoveryToken("a".repeat(43)).fingerprint(),new PlanContract(PlanCode.BASIC,new PlanPrice(new BigDecimal("99.00"),"PEN",BillingPeriod.MONTHLY),Set.of(PlanFeature.PRODUCTION_RECORDS)),Instant.now(),PurchaseState.PENDING_PAYMENT,null,null,null,null,null);}
}
