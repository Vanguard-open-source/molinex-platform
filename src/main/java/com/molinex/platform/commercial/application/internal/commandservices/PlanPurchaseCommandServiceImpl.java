package com.molinex.platform.commercial.application.internal.commandservices;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import com.molinex.platform.commercial.domain.model.commands.*;
import com.molinex.platform.commercial.application.commandservices.PlanPurchaseCommandService;
import com.molinex.platform.commercial.domain.model.queries.GetPlanPurchaseQuery;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.*;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.application.internal.outboundservices.acl.PurchaseCustomerAccess;
import com.molinex.platform.shared.application.result.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
@Service @RequiredArgsConstructor
public class PlanPurchaseCommandServiceImpl implements PlanPurchaseCommandService {
 private final PlanPurchaseRepository purchases;
 private final SubscriptionPlanRepository plans;
 private final VisitorCheckoutGateway gateway;
 private final PurchaseCustomerAccess customers;
 private final TransactionTemplate transactions;
 public Result<PlanPurchase,ApplicationError> handle(StartPlanPurchaseCommand c){
  if(!PurchaseRecoveryToken.isValid(c.token()))return denied();
  String email=c.email().trim().toLowerCase(Locale.ROOT);
  try { return transactions.execute(tx->{
   var old=purchases.lock(c.id());
   if(old.isPresent()){
    if(!authorized(old.get(),c.token()))return denied();
    if(!old.get().getEmail().equals(email)||old.get().getContract().planCode()!=c.planCode())return conflict();
    return Result.success(old.get());
   }
   if(customers.exists(email))return conflict();
   var plan=plans.findByCode(c.planCode());
   if(plan.isEmpty()||plan.get().price().isEmpty())return Result.failure(ApplicationError.businessRuleViolation("Purchase","validation.purchase.quotation"));
   var p=plan.get();gateway.requireAvailable();
   return Result.success(purchases.save(new PlanPurchase(c.id(),email,new PurchaseRecoveryToken(c.token()).fingerprint(),new PlanContract(p.code(),p.price().orElseThrow(),p.features()),Instant.now(),PurchaseState.PENDING_PAYMENT,null,null,null,null,null)));
  }); } catch(PaymentGatewayException ex){return unavailable();}
 }
 public Result<HostedCheckout,ApplicationError> handle(CreatePlanPurchaseCheckoutCommand q){
  try{return transactions.execute(tx->{
   var p=purchases.lock(q.id());if(p.isEmpty()||!authorized(p.get(),q.token()))return denied();
   var v=p.get();if(v.getState()!=PurchaseState.PENDING_PAYMENT)return conflict();
   if(customers.exists(v.getEmail()))return conflict();
   var intent=PaymentCheckout.forPurchase(v);HostedCheckout session;
   if(v.getSessionId()!=null)session=gateway.retrieve(intent,v.getSessionId());
   else {
    if(v.getCreatedAt().plusSeconds(20*3600).isBefore(Instant.now())){v.expire();purchases.save(v);return conflict();}
    session=gateway.createVisitor(intent,v.getContract(),v.getEmail());
   }
   v.link(session.id(),session.url(),session.expiresAt());
   if("expired".equals(session.status()))v.expire();purchases.save(v);
   if(!"open".equals(session.status()))return conflict();
   return Result.success(session);
  });}catch(PaymentGatewayException ex){return Result.failure(new ApplicationError("PAYMENT_UNAVAILABLE","Payment unavailable","error.payment-unavailable.message"));}
 }
 public Result<PlanPurchase,ApplicationError> handle(CancelPlanPurchaseCommand q){
  try{return transactions.execute(tx->{
   var found=purchases.lock(q.id());if(found.isEmpty()||!authorized(found.get(),q.token()))return denied();
   var p=found.get();if(p.getState()!=PurchaseState.PENDING_PAYMENT)return conflict();
   if(p.getSessionId()!=null){
    var session=gateway.retrieve(PaymentCheckout.forPurchase(p),p.getSessionId());
    if("complete".equals(session.status()))return conflict();
    if("open".equals(session.status()))session=gateway.expire(PaymentCheckout.forPurchase(p));
    if(!"expired".equals(session.status()))return conflict();
   }
   p.expire();return Result.success(purchases.save(p));
  });}catch(PaymentGatewayException ex){return Result.failure(new ApplicationError("PAYMENT_UNAVAILABLE","Payment unavailable","error.payment-unavailable.message"));}
 }
 private static boolean authorized(PlanPurchase p,String token){return PurchaseRecoveryToken.isValid(token)&&new PurchaseRecoveryToken(token).matchesHash(p.getTokenHash());}
 private static <T> Result<T,ApplicationError> denied(){return Result.failure(ApplicationError.notFound("Purchase","private"));}
 private static <T> Result<T,ApplicationError> conflict(){return Result.failure(ApplicationError.conflict("Purchase","error.purchase-conflict.message"));}
 private static <T> Result<T,ApplicationError> unavailable(){return Result.failure(new ApplicationError("PAYMENT_UNAVAILABLE","Payment unavailable","error.payment-unavailable.message"));}
}
