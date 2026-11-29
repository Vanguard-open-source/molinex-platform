package com.molinex.platform.commercial.interfaces.acl;
import com.molinex.platform.shared.application.result.*;
import java.util.UUID;
/** IAM owns identity; Commercial owns proof of purchase and the paid subscription. */
public interface PaidPurchaseFacade {
 Result<PurchaseRegistrationReservation,ApplicationError> lockPaidPurchase(UUID id,String token,String email);
 void reserveRegistration(UUID id,long userId,long millId);
 void attachPaidPurchase(UUID id,long userId,long millId);
}
