package com.molinex.platform.commercial.domain.model.aggregates;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;
import java.time.Instant;
import java.util.UUID;
/** A commercial purchase exists before IAM creates a customer or a mill. */
@Getter
public final class PlanPurchase extends AbstractDomainAggregateRoot<PlanPurchase> {
 private final UUID id;
 private final String email;
 private final String tokenHash;
 private final PlanContract contract;
 private final Instant createdAt;
 private PurchaseState state;
 private String sessionId;
 private String checkoutUrl;
 private Instant expiresAt;
 private Long millId;
 private Long userId;
 public PlanPurchase(UUID id,String email,String tokenHash,PlanContract contract,Instant createdAt,
   PurchaseState state,String sessionId,String checkoutUrl,Instant expiresAt,Long millId,Long userId) {
  this.id=java.util.Objects.requireNonNull(id);this.email=java.util.Objects.requireNonNull(email);
  this.tokenHash=java.util.Objects.requireNonNull(tokenHash);this.contract=java.util.Objects.requireNonNull(contract);
  this.createdAt=java.util.Objects.requireNonNull(createdAt);this.state=java.util.Objects.requireNonNull(state);
  this.sessionId=sessionId;this.checkoutUrl=checkoutUrl;this.expiresAt=expiresAt;this.millId=millId;this.userId=userId;
 }
 public void link(String id,String url,Instant expires) {
  if(sessionId!=null&&!sessionId.equals(id))throw new IllegalStateException("validation.purchase.session");
  sessionId=id;checkoutUrl=url;expiresAt=expires;
 }
 public void confirmPaid() {
  if(state==PurchaseState.PAID||state==PurchaseState.REGISTERED)return;
  state=PurchaseState.PAID;
  registerDomainEvent(new com.molinex.platform.commercial.domain.model.events.PlanPurchasePaid(id,Instant.now()));
 }
 public void expire() { if(state==PurchaseState.PENDING_PAYMENT)state=PurchaseState.EXPIRED; }
 public void reserveRegistration(long user,long mill) {
  if(state!=PurchaseState.PAID || userId!=null && (userId!=user || millId!=mill))throw new IllegalStateException("validation.purchase.reserved");
  userId=user;millId=mill;
 }
 public void claim(long user,long mill) {
  if(state!=PurchaseState.PAID)throw new IllegalStateException("validation.purchase.unpaid");
  userId=user;millId=mill;state=PurchaseState.REGISTERED;
  registerDomainEvent(new com.molinex.platform.commercial.domain.model.events.PlanPurchaseRegistered(id,user,mill));
 }
}
