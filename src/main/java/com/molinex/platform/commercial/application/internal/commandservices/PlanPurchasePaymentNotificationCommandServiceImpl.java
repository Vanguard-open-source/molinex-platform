package com.molinex.platform.commercial.application.internal.commandservices;
import com.molinex.platform.commercial.application.commandservices.PlanPurchasePaymentNotificationCommandService;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.repositories.PlanPurchaseRepository;
import com.molinex.platform.commercial.domain.model.valueobjects.PurchaseState;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class PlanPurchasePaymentNotificationCommandServiceImpl implements PlanPurchasePaymentNotificationCommandService {
 private final PlanPurchaseRepository purchases;
 private final VisitorCheckoutGateway gateway;
 private final TransactionTemplate transactions;
 /** Called only after signature verification. Re-read Stripe; never activate from a redirect. */
 public boolean handle(VerifiedPaymentNotification n){
  if(n.checkoutKey()==null||purchases.find(n.checkoutKey()).isEmpty())return false;
  if(purchases.find(n.checkoutKey()).orElseThrow().getState()==PurchaseState.REGISTERED)return false;
  transactions.executeWithoutResult(tx->{
   var p=purchases.lock(n.checkoutKey()).orElseThrow();
   if(p.getState()==PurchaseState.REGISTERED)return;
   var session=gateway.retrieve(PaymentCheckout.forPurchase(p),n.checkoutEvent()?n.objectId():p.getSessionId());
   p.link(session.id(),session.url(),session.expiresAt());
   if("expired".equals(session.status()))p.expire();
   else if(session.subscriptionReference()!=null){
    var payment=gateway.snapshot(PaymentCheckout.forPurchase(p),p.getContract(),session.subscriptionReference());
    if(!n.checkoutEvent()&&!payment.subscriptionReference().equals(n.objectId()))throw new PaymentGatewayException();
    if(payment.state()==PaymentSnapshot.State.PAID)p.confirmPaid();
   }
   purchases.save(p);
  });return true;
 }

}
