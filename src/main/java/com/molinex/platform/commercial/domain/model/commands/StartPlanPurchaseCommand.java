package com.molinex.platform.commercial.domain.model.commands;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanCode;
import java.util.UUID;
public record StartPlanPurchaseCommand(UUID id,String email,PlanCode planCode,String token) {}
