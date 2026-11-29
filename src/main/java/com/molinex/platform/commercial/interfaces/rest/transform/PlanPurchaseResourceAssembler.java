package com.molinex.platform.commercial.interfaces.rest.transform;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import com.molinex.platform.commercial.interfaces.rest.resources.PlanPurchaseResource;
public final class PlanPurchaseResourceAssembler {
 private PlanPurchaseResourceAssembler(){}
 public static PlanPurchaseResource toResource(PlanPurchase p){return new PlanPurchaseResource(p.getId(),p.getEmail(),p.getContract().planCode(),p.getState());}
}
