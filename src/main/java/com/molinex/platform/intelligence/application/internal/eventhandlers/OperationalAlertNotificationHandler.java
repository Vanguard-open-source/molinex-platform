package com.molinex.platform.intelligence.application.internal.eventhandlers;
import com.molinex.platform.intelligence.application.outboundservices.NotificationPort;
import com.molinex.platform.intelligence.domain.model.events.OperationalAlertGenerated;
import com.molinex.platform.intelligence.domain.model.valueobjects.AlertId;
import com.molinex.platform.intelligence.domain.repositories.AlertRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.annotation.*;
import org.slf4j.*;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class OperationalAlertNotificationHandler {
    private static final Logger log=LoggerFactory.getLogger(OperationalAlertNotificationHandler.class);
    private final NotificationPort notifications;
    private final AlertRepository alerts;
    @TransactionalEventListener
    @Transactional(propagation=Propagation.REQUIRES_NEW,readOnly=true)
    public void on(OperationalAlertGenerated e) {
        try { alerts.findById(new AlertId(e.alertId())).ifPresent(notifications::sendOperationalAlert); }
        catch(RuntimeException ex) { log.error("External notification failed for alert {}; persisted alert remains available",e.alertId()); }
    }
}
