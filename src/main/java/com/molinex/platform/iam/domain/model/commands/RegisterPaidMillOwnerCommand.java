package com.molinex.platform.iam.domain.model.commands;
import java.util.UUID;
public record RegisterPaidMillOwnerCommand(RegisterMillOwnerCommand registration,UUID purchaseId,String purchaseToken) {}
