package com.molinex.platform.intelligence.application.internal.eventhandlers;
import com.molinex.platform.intelligence.application.commandservices.IntelligenceCommandService;
import com.molinex.platform.intelligence.domain.model.commands.*;
import com.molinex.platform.intelligence.domain.model.events.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Policies issue business commands after the originating aggregate has committed. */
@Component @RequiredArgsConstructor
public class OperationalIntelligencePolicies {
    private final IntelligenceCommandService commands;
    @TransactionalEventListener
    public void evaluate(OperationalReadingRecorded event) {
        var result = commands.handle(new DetectOperationalAnomalyCommand(event.readingId()));
        if (!result.isSuccess()) throw new IllegalStateException(result.error().message());
    }
    @TransactionalEventListener
    public void alert(OperationalAnomalyDetected event) {
        var result = commands.handle(new GenerateOperationalAlertCommand(event.anomalyId()));
        if (!result.isSuccess()) throw new IllegalStateException(result.error().message());
    }
}
