package com.molinex.platform.commercial.application.internal.outboundservices.payments;
import java.util.UUID;
/** Produced only after authenticating the unmodified provider payload. */
public record VerifiedPaymentNotification(String eventId, String type, UUID checkoutKey, String objectId) {
    public boolean checkoutEvent() { return type.startsWith("checkout.session."); }
}
