package com.molinex.platform.commercial.infrastructure.integration.stripe;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.PaymentGatewayException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class StripeWebhookVerifierTests {
    private static final String SECRET="whsec_unit_fixture_only";
    private static final long NOW=1795773600;
    private final StripePaymentProperties properties=configured();
    private final StripeWebhookVerifier verifier=new StripeWebhookVerifier(properties,new JsonMapper(),Clock.fixed(Instant.ofEpochSecond(NOW),ZoneOffset.UTC));
    private static final String KEY="5239e639-3ecb-41b3-80cb-4e822997d46a";
    private String body() { return "{\"id\":\"evt_fixture\",\"type\":\"checkout.session.completed\",\"api_version\":\"2025-06-30.basil\",\"livemode\":false,\"data\":{\"object\":{\"id\":\"cs_test_fixture\",\"metadata\":{\"molinex_checkout_key\":\""+KEY+"\"}}}}"; }

    @Test void validatesRawPayloadAndAcceptsRotatingV1SignaturesAndUnknownDebugEntries() throws Exception {
        var payload=body().getBytes(StandardCharsets.UTF_8);
        String header="destination=we_fixture,v0=ignored,v1="+"0".repeat(64)+","+sign(body(),NOW)+",payload=untrusted,secret=untrusted";
        var notification=verifier.verify(payload,header);
        assertEquals(UUID.fromString(KEY),notification.checkoutKey());assertEquals("cs_test_fixture",notification.objectId());
        String newer=body().replace("2025-06-30.basil","2026-11-17.clover");
        assertEquals(notification.checkoutKey(),verifier.verify(newer.getBytes(StandardCharsets.UTF_8),sign(newer,NOW)).checkoutKey());
    }
    @Test void rejectsTamperingAndReformattingRatherThanSigningParsedJson() throws Exception {
        String signed=sign(body(),NOW);
        assertThrows(IllegalArgumentException.class,()->verifier.verify(body().replace("fixture","forged").getBytes(StandardCharsets.UTF_8),signed));
        assertThrows(IllegalArgumentException.class,()->verifier.verify((" "+body()).getBytes(StandardCharsets.UTF_8),signed));
        assertThrows(IllegalArgumentException.class,()->verifier.verify(body().getBytes(StandardCharsets.UTF_8),null));
    }
    @Test void rejectsOldFutureAndDowngradedSignatures() throws Exception {
        for(long timestamp:List.of(NOW-301,NOW+301)) {
            String header=sign(body(),timestamp);
            assertThrows(IllegalArgumentException.class,()->verifier.verify(body().getBytes(StandardCharsets.UTF_8),header));
        }
        assertThrows(IllegalArgumentException.class,()->verifier.verify(body().getBytes(StandardCharsets.UTF_8),sign(body(),NOW).replace("v1=","v0=")));
    }
    @Test void signedLiveConnectedAccountAndMissingSnapshotVersionsAreRejected() throws Exception {
        for(String value:List.of(body().replace("false","true"),body().replace("\"api_version\":\"2025-06-30.basil\"","\"api_version\":null"),
                body().replace("\"livemode\"","\"account\":\"acct_other\",\"livemode\""))) {
            String header=sign(value,NOW);
            assertThrows(IllegalArgumentException.class,()->verifier.verify(value.getBytes(StandardCharsets.UTF_8),header));
        }
    }
    @Test void invoiceMetadataRoutesToItsOwningSubscriptionAndUnrelatedEventsAreIgnored() throws Exception {
        String invoice="{\"id\":\"evt_invoice\",\"type\":\"invoice.paid\",\"api_version\":\"2025-06-30.basil\",\"livemode\":false,\"data\":{\"object\":{\"id\":\"in_fixture\",\"parent\":{\"subscription_details\":{\"subscription\":\"sub_fixture\",\"metadata\":{\"molinex_checkout_key\":\""+KEY+"\"}}}}}}";
        var notification=verifier.verify(invoice.getBytes(StandardCharsets.UTF_8),sign(invoice,NOW));
        assertEquals("sub_fixture",notification.objectId());assertEquals(UUID.fromString(KEY),notification.checkoutKey());
        String unrelated=body().replace("checkout.session.completed","customer.created");
        assertNull(verifier.verify(unrelated.getBytes(StandardCharsets.UTF_8),sign(unrelated,NOW)).checkoutKey());
    }
    @Test void disabledAndLiveConfigurationsDoNotSimulatePayments() {
        properties.setEnabled(false);
        assertThrows(PaymentGatewayException.class,()->verifier.verify(body().getBytes(StandardCharsets.UTF_8),"anything"));
        properties.setEnabled(true);properties.setSecretKey("rkcs_test_unit_fixture");properties.validate();
        properties.setSecretKey("rkcs_live_not_allowed");
        assertThrows(IllegalArgumentException.class,properties::validate);
        properties.setSecretKey("sk_live_not_allowed");
        assertThrows(IllegalArgumentException.class,properties::validate);
        properties.setSecretKey("sk_test_unit_fixture");properties.setSuccessUrl("http://outside.example.test/return");
        assertThrows(IllegalArgumentException.class,properties::validate);
    }
    static StripePaymentProperties configured() {
        var p=new StripePaymentProperties();p.setEnabled(true);p.setSecretKey("sk_test_unit_fixture");p.setWebhookSecret(SECRET);
        p.setSuccessUrl("http://localhost:5173/subscriptions?payment=success");p.setCancelUrl("http://localhost:5173/subscriptions?payment=canceled");p.validate();return p;
    }
    private String sign(String value,long timestamp) throws Exception {
        var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
        return "t="+timestamp+",v1="+HexFormat.of().formatHex(mac.doFinal((timestamp+"."+value).getBytes(StandardCharsets.UTF_8)));
    }
}
