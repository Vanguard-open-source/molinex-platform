package com.molinex.platform.commercial.domain.model.commands;
import java.util.UUID;
public record CancelPlanPurchaseCommand(UUID id,String token) { @Override public String toString(){return "CancelPlanPurchaseCommand[REDACTED]";} }
