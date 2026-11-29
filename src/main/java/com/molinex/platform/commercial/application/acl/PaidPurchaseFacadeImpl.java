package com.molinex.platform.commercial.application.acl;
import com.molinex.platform.commercial.interfaces.acl.*;
import com.molinex.platform.commercial.domain.repositories.*;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.application.internal.commandservices.*;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.shared.application.result.*;
import com.molinex.platform.shared.application.tenancy.MillScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import lombok.RequiredArgsConstructor;
import java.util.*;
import java.time.Instant;
@Service @RequiredArgsConstructor @Transactional(propagation=Propagation.MANDATORY)
public class PaidPurchaseFacadeImpl implements PaidPurchaseFacade {
 private final PlanPurchaseRepository purchases;
 private final VisitorCheckoutGateway gateway;
 private final SubscriptionRepository subscriptions;
 private final PaymentCheckoutStore checkouts;
 private final MillScope scope;
 private final ConfirmedSubscriptionPaymentService confirmed;
 private final org.springframework.transaction.support.TransactionTemplate transactions;
 public Result<PurchaseRegistrationReservation,ApplicationError> lockPaidPurchase(UUID id,String token,String email){
  if(id==null)return invalid();
  var found=purchases.lock(id);
  if(found.isEmpty()||(!PurchaseRecoveryToken.isValid(token)||!new PurchaseRecoveryToken(token).matchesHash(found.get().getTokenHash())))return invalid();
  var p=found.get();
  if(!p.getEmail().equalsIgnoreCase(email)||p.getState()!=PurchaseState.PAID)return invalid();
  // The webhook must already have marked PAID; a provider read alone cannot bypass it.
  var intent=PaymentCheckout.forPurchase(p);var session=gateway.retrieve(intent,p.getSessionId());
  if(session.subscriptionReference()==null)return invalid();
  var payment=gateway.snapshot(intent,p.getContract(),session.subscriptionReference());
  if(payment.state()!=PaymentSnapshot.State.PAID||payment.period()==null||!payment.period().contains(Instant.now()))return invalid();
  return Result.success(new PurchaseRegistrationReservation(p.getEmail(),p.getUserId(),p.getMillId()));
 }
 public void reserveRegistration(UUID id,long userId,long millId){
  var p=purchases.lock(id).orElseThrow();p.reserveRegistration(userId,millId);purchases.save(p);
 }
 /** Registration is durable first. A new tenant session then fulfills the same purchase, safely retryable. */
 @Transactional(propagation=Propagation.NOT_SUPPORTED)
 public void attachPaidPurchase(UUID id,long userId,long millId){
  scope.run(millId,()->transactions.executeWithoutResult(tx->{
   var p=purchases.lock(id).orElseThrow();
   if(p.getUserId()==null || p.getUserId()!=userId || p.getMillId()!=millId)throw new IllegalStateException("validation.purchase.reserved");
   if(p.getState()==PurchaseState.REGISTERED)return;
   if(p.getState()!=PurchaseState.PAID)throw new IllegalStateException("validation.purchase.unpaid");
   var intent=PaymentCheckout.forPurchase(p);var session=gateway.retrieve(intent,p.getSessionId());
   var payment=gateway.snapshot(intent,p.getContract(),session.subscriptionReference());
   if(payment.state()!=PaymentSnapshot.State.PAID)throw new PaymentGatewayException();
   if(subscriptions.findCurrent().isPresent())throw new IllegalStateException("validation.purchase.duplicate");
   var sub=subscriptions.save(Subscription.request(new SubscribedMillId(millId),p.getContract(),Instant.now()));
   confirmed.apply(sub,payment,Instant.now());subscriptions.save(sub);
   checkouts.save(new PaymentCheckout(p.getId(),millId,sub.getId().value(),p.getCreatedAt(),p.getSessionId(),p.getCheckoutUrl(),p.getExpiresAt()));
   p.claim(userId,millId);purchases.save(p);
  }));
 }
 private Result<PurchaseRegistrationReservation,ApplicationError> invalid(){return Result.failure(ApplicationError.businessRuleViolation("Purchase","validation.purchase.paid-required"));}
}
