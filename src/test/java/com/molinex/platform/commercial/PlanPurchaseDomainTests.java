package com.molinex.platform.commercial;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import com.molinex.platform.commercial.domain.model.events.*;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class PlanPurchaseDomainTests {
 private PlanPurchase purchase(){return new PlanPurchase(UUID.randomUUID(),"buyer@example.test",new PurchaseRecoveryToken("a".repeat(43)).fingerprint(),new PlanContract(PlanCode.BASIC,new PlanPrice(new BigDecimal("99.00"),"PEN",BillingPeriod.MONTHLY),Set.of(PlanFeature.PRODUCTION_RECORDS)),Instant.now(),PurchaseState.PENDING_PAYMENT,null,null,null,null,null);}
 @Test void recoveryCredentialIsValidatedHashedAndRedacted(){var token=new PurchaseRecoveryToken("a".repeat(43));assertNotEquals(token.value(),token.fingerprint());assertTrue(token.matchesHash(token.fingerprint()));assertFalse(new PurchaseRecoveryToken("b".repeat(43)).matchesHash(token.fingerprint()));assertFalse(token.toString().contains(token.value()));assertThrows(IllegalArgumentException.class,()->new PurchaseRecoveryToken("short"));}
 @Test void repeatedPaymentConfirmationRaisesOnlyOneEvent(){var p=purchase();p.confirmPaid();p.confirmPaid();assertEquals(PurchaseState.PAID,p.getState());assertEquals(1,p.domainEvents().stream().filter(PlanPurchasePaid.class::isInstance).count());}
 @Test void unpaidPurchaseCannotReserveOrClaimIdentity(){var p=purchase();assertThrows(IllegalStateException.class,()->p.reserveRegistration(1,2));assertThrows(IllegalStateException.class,()->p.claim(1,2));assertNull(p.getUserId());assertNull(p.getMillId());}
 @Test void reservedPaidPurchaseCanResumeOnlyTheSameIdentity(){var p=purchase();p.confirmPaid();p.reserveRegistration(1,2);p.reserveRegistration(1,2);assertThrows(IllegalStateException.class,()->p.reserveRegistration(3,4));p.claim(1,2);assertEquals(PurchaseState.REGISTERED,p.getState());assertEquals(1,p.domainEvents().stream().filter(PlanPurchaseRegistered.class::isInstance).count());}
 @Test void boundCheckoutCannotBeReplacedAndPaidPurchaseCannotExpire(){var p=purchase();p.link("test-session","https://example.test",Instant.now().plusSeconds(60));assertThrows(IllegalStateException.class,()->p.link("another-session","https://example.test",Instant.now()));p.confirmPaid();p.expire();assertEquals(PurchaseState.PAID,p.getState());}
}
