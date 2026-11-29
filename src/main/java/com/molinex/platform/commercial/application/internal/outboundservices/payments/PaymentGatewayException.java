package com.molinex.platform.commercial.application.internal.outboundservices.payments;
/** Deliberately excludes provider bodies, credentials and card/customer data. */
public class PaymentGatewayException extends RuntimeException {
    public PaymentGatewayException() { super("error.payment-unavailable.message"); }
}
