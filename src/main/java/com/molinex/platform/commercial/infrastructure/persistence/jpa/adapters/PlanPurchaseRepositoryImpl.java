package com.molinex.platform.commercial.infrastructure.persistence.jpa.adapters;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.PlanPurchaseRepository;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.entities.PlanPurchasePersistenceEntity;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.embeddables.PlanContractPersistenceEmbeddable;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.repositories.PlanPurchasePersistenceRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.*;
@Repository @RequiredArgsConstructor @Transactional
public class PlanPurchaseRepositoryImpl implements PlanPurchaseRepository {
 private final PlanPurchasePersistenceRepository persistence;
 private final com.molinex.platform.shared.infrastructure.events.DomainEventPublisher events;
 public Optional<PlanPurchase> find(UUID id){return persistence.findByPublicId(id.toString()).map(this::domain);}
 public Optional<PlanPurchase> lock(UUID id){return persistence.lockByPublicId(id.toString()).map(this::domain);}
 public PlanPurchase save(PlanPurchase p){
  var row=persistence.findByPublicId(p.getId().toString()).orElseGet(PlanPurchasePersistenceEntity::new);
  if(row.getId()==null){
   row.setPublicId(p.getId().toString());row.setEmail(p.getEmail());row.setTokenHash(p.getTokenHash());row.setCreatedAt(p.getCreatedAt());
   var c=new PlanContractPersistenceEmbeddable();c.setPlanCode(p.getContract().planCode());c.setAmount(p.getContract().price().amount());
   c.setCurrency(p.getContract().price().currency());c.setBillingPeriod(p.getContract().price().billingPeriod());c.setFeatures(p.getContract().features());row.setContract(c);
  }
  row.setReservedEmail(p.getState()==PurchaseState.PENDING_PAYMENT || p.getState()==PurchaseState.PAID ? p.getEmail() : null);
  row.setState(p.getState());row.setSessionId(p.getSessionId());row.setCheckoutUrl(p.getCheckoutUrl());row.setExpiresAt(p.getExpiresAt());row.setMillId(p.getMillId());row.setUserId(p.getUserId());
  persistence.saveAndFlush(row);events.publishAndClearEvents(p);return p;
 }
 private PlanPurchase domain(PlanPurchasePersistenceEntity r){
  var c=r.getContract();return new PlanPurchase(UUID.fromString(r.getPublicId()),r.getEmail(),r.getTokenHash(),
   new PlanContract(c.getPlanCode(),new PlanPrice(c.getAmount(),c.getCurrency(),c.getBillingPeriod()),c.getFeatures()),r.getCreatedAt(),r.getState(),r.getSessionId(),r.getCheckoutUrl(),r.getExpiresAt(),r.getMillId(),r.getUserId());
 }
}
