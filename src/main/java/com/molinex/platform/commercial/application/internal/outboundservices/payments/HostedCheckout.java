package com.molinex.platform.commercial.application.internal.outboundservices.payments;
import java.time.Instant;
public record HostedCheckout(String id, String url, Instant expiresAt, String status, String subscriptionReference) {}
