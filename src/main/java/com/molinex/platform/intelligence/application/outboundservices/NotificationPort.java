package com.molinex.platform.intelligence.application.outboundservices;
import com.molinex.platform.intelligence.domain.model.aggregates.Alert;
public interface NotificationPort { void sendOperationalAlert(Alert alert); }

