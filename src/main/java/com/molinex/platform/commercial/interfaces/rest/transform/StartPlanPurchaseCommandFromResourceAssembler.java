package com.molinex.platform.commercial.interfaces.rest.transform;
import com.molinex.platform.commercial.domain.model.commands.StartPlanPurchaseCommand;
import com.molinex.platform.commercial.interfaces.rest.resources.StartPlanPurchaseResource;
public final class StartPlanPurchaseCommandFromResourceAssembler {
 private StartPlanPurchaseCommandFromResourceAssembler(){}
 public static StartPlanPurchaseCommand toCommand(StartPlanPurchaseResource resource,String token){return new StartPlanPurchaseCommand(resource.id(),resource.email(),resource.planCode(),token);}
}
