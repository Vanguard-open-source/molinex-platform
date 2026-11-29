package com.molinex.platform.commercial.interfaces.rest.resources;
import java.time.Instant;
public record SubscriptionCheckoutResource(String sessionId,String url,Instant expiresAt) {}
