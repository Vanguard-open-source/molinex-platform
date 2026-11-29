package com.molinex.platform.iam.application.internal.outboundservices.acl;
import com.molinex.platform.commercial.interfaces.acl.PaidPurchaseFacade;
import com.molinex.platform.shared.application.result.*;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import java.util.UUID;
@Component @RequiredArgsConstructor
public class RegistrationPurchaseAccess {
 private final PaidPurchaseFacade commercial;
 public Result<com.molinex.platform.commercial.interfaces.acl.PurchaseRegistrationReservation,ApplicationError> verify(UUID id,String token,String email){return commercial.lockPaidPurchase(id,token,email);}
 public void reserve(UUID id,long user,long mill){commercial.reserveRegistration(id,user,mill);}
 public void attach(UUID id,long user,long mill){commercial.attachPaidPurchase(id,user,mill);}
}
