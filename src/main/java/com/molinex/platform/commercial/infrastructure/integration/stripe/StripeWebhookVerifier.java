package com.molinex.platform.commercial.infrastructure.integration.stripe;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.*;

@Component
public class StripeWebhookVerifier implements PaymentNotificationVerifier {
    private static final Set<String> TYPES=Set.of("checkout.session.completed","checkout.session.expired","checkout.session.async_payment_succeeded",
            "checkout.session.async_payment_failed","invoice.paid","invoice.payment_failed","customer.subscription.updated","customer.subscription.deleted");
    private final StripePaymentProperties properties;private final JsonMapper json;private final Clock clock;
    @Autowired public StripeWebhookVerifier(StripePaymentProperties properties,JsonMapper json) { this(properties,json,Clock.systemUTC()); }
    StripeWebhookVerifier(StripePaymentProperties properties,JsonMapper json,Clock clock) { this.properties=properties;this.json=json;this.clock=clock; }
    public VerifiedPaymentNotification verify(byte[] payload,String signature) {
        if(!properties.isEnabled())throw new PaymentGatewayException();
        try {
            if(payload.length==0 || payload.length>1024*1024 || signature==null || signature.length()>8192)throw invalid();
            String timestamp=null;var signatures=new ArrayList<String>();
            for(String part:signature.split(",")) {
                var pair=part.trim().split("=",2);if(pair.length!=2)continue;
                if("t".equals(pair[0])) { if(timestamp!=null)throw invalid();timestamp=pair[1]; }
                if("v1".equals(pair[0]))signatures.add(pair[1]);
            }
            if(timestamp==null || !timestamp.matches("[0-9]{1,19}"))throw invalid();
            long t=Long.parseLong(timestamp),now=clock.instant().getEpochSecond();
            if(t<now-300 || t>now+300)throw invalid();
            var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(properties.getWebhookSecret().getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
            mac.update((timestamp+".").getBytes(StandardCharsets.US_ASCII));var expected=mac.doFinal(payload);boolean matches=false;
            for(String entry:signatures)if(entry.matches("[0-9a-fA-F]{64}"))matches|=MessageDigest.isEqual(expected,HexFormat.of().parseHex(entry));
            if(!matches)throw invalid();
            var event=json.readTree(payload);
            if(!event.path("livemode").isBoolean() || event.path("livemode").asBoolean() || event.hasNonNull("account") || event.hasNonNull("context"))throw invalid();
            String id=event.path("id").asText(""),type=event.path("type").asText("");
            if(!id.matches("evt_[A-Za-z0-9_]{1,250}"))throw invalid();
            if(!TYPES.contains(type))return new VerifiedPaymentNotification(id,type,null,null);
            // Snapshot routing uses stable IDs/metadata only; authoritative reads use the pinned REST API.
            if(!event.path("api_version").isTextual() || !event.path("api_version").asText().matches("20[0-9]{2}-[0-9]{2}-[0-9]{2}(?:\\.[a-z]+)?"))throw invalid();
            var object=event.path("data").path("object");
            String key=object.path("metadata").path("molinex_checkout_key").asText("");
            String objectId=object.path("id").asText("");
            if(type.startsWith("invoice.")) {
                var details=object.path("parent").path("subscription_details");
                key=details.path("metadata").path("molinex_checkout_key").asText("");
                objectId=details.path("subscription").isTextual()?details.path("subscription").asText():details.path("subscription").path("id").asText("");
            }
            if(key.isEmpty())return new VerifiedPaymentNotification(id,type,null,null);
            if(!objectId.matches(type.startsWith("checkout.")?"cs_test_[A-Za-z0-9_]+":"sub_[A-Za-z0-9_]+"))throw invalid();
            return new VerifiedPaymentNotification(id,type,UUID.fromString(key),objectId);
        } catch(PaymentGatewayException ex) { throw ex; }
        catch(Exception ex) { throw invalid(); }
    }
    private IllegalArgumentException invalid() { return new IllegalArgumentException("validation.payment.webhook.invalid"); }
}
