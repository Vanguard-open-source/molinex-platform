package com.molinex.platform.commercial.infrastructure.integration.stripe;

import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

/** Stripe REST adapter. API/JSON, credentials and minor-unit conversion stay outside the domain. */
@Component
public class StripeSubscriptionPaymentGateway implements SubscriptionPaymentGateway {
    private final StripePaymentProperties properties;
    private final JsonMapper json;
    private final HttpClient http;
    private final URI base;
    @Autowired public StripeSubscriptionPaymentGateway(StripePaymentProperties properties,JsonMapper json) {
        this(properties,json,HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build(),URI.create("https://api.stripe.com/v1/"));
    }
    StripeSubscriptionPaymentGateway(StripePaymentProperties properties,JsonMapper json,HttpClient http,URI base) {
        this.properties=properties;this.json=json;this.http=http;this.base=base;
    }
    public void requireAvailable() { if(!properties.isEnabled())throw new PaymentGatewayException(); }
    public HostedCheckout create(PaymentCheckout intent,PlanContract contract) {
        return createSession(intent,contract,null,properties.getSuccessUrl(),properties.getCancelUrl());
    }
    public HostedCheckout createVisitor(PaymentCheckout intent,PlanContract contract,String email) {
        var configured=URI.create(properties.getSuccessUrl());
        String origin=configured.getScheme()+"://"+configured.getAuthority();
        return createSession(intent,contract,email,origin+"/commercial/purchase?payment=returned",origin+"/commercial/purchase?payment=canceled");
    }
    private HostedCheckout createSession(PaymentCheckout intent,PlanContract contract,String email,String success,String cancel) {
        requireAvailable();
        var fields=new LinkedHashMap<String,String>();
        fields.put("mode","subscription");fields.put("payment_method_types[0]","card");
        fields.put("success_url",success);fields.put("cancel_url",cancel);
        if(email!=null)fields.put("customer_email",email);
        fields.put("client_reference_id",intent.key().toString());
        fields.put("metadata[molinex_checkout_key]",intent.key().toString());
        fields.put("subscription_data[metadata][molinex_checkout_key]",intent.key().toString());
        fields.put("line_items[0][quantity]","1");
        fields.put("line_items[0][price_data][currency]",contract.price().currency().toLowerCase(Locale.ROOT));
        fields.put("line_items[0][price_data][unit_amount]",Long.toString(minorUnits(contract.price())));
        fields.put("line_items[0][price_data][recurring][interval]",contract.price().billingPeriod()==BillingPeriod.MONTHLY?"month":"year");
        fields.put("line_items[0][price_data][product_data][name]","Molinex "+contract.planCode().name());
        return checkout(request("POST","checkout/sessions",fields,"molinex-checkout-"+intent.key()),intent,null);
    }
    public HostedCheckout retrieve(PaymentCheckout intent,String id) {
        validId(id,"cs_test_");
        return checkout(request("GET","checkout/sessions/"+id,Map.of(),null),intent,id);
    }
    public HostedCheckout expire(PaymentCheckout intent) {
        validId(intent.sessionId(),"cs_test_");
        return checkout(request("POST","checkout/sessions/"+intent.sessionId()+"/expire",Map.of(),"molinex-expire-"+intent.key()),intent,intent.sessionId());
    }
    public PaymentSnapshot snapshot(PaymentCheckout intent,PlanContract contract,String id) {
        validId(id,"sub_");
        var value=request("GET","subscriptions/"+id+"?expand%5B%5D=latest_invoice",Map.of(),null);
        sandbox(value);
        if(!id.equals(text(value,"id")) || !intent.key().toString().equals(text(value.path("metadata"),"molinex_checkout_key")))throw new PaymentGatewayException();
        var items=value.path("items");var data=items.path("data");
        if(!data.isArray() || data.size()!=1 || items.path("has_more").asBoolean(false))throw new PaymentGatewayException();
        var item=data.get(0);var price=item.path("price");
        if(item.path("quantity").asLong(-1)!=1 || price.path("unit_amount").asLong(-1)!=minorUnits(contract.price())
                || !contract.price().currency().equalsIgnoreCase(text(price,"currency"))
                || !(contract.price().billingPeriod()==BillingPeriod.MONTHLY?"month":"year").equals(text(price.path("recurring"),"interval"))
                || price.path("recurring").path("interval_count").asLong(-1)!=1)throw new PaymentGatewayException();
        var state=switch(text(value,"status")) {
            case "canceled" -> PaymentSnapshot.State.CANCELED;
            case "incomplete_expired" -> PaymentSnapshot.State.EXPIRED;
            case "past_due","unpaid","paused" -> PaymentSnapshot.State.PAST_DUE;
            case "active" -> paid(value.path("latest_invoice"),contract.price(),id,item)?PaymentSnapshot.State.PAID:PaymentSnapshot.State.PAST_DUE;
            default -> PaymentSnapshot.State.PENDING;
        };
        SubscriptionPeriod period=null;
        if(state==PaymentSnapshot.State.PAID) {
            try { period=new SubscriptionPeriod(Instant.ofEpochSecond(item.path("current_period_start").asLong(0)),
                    Instant.ofEpochSecond(item.path("current_period_end").asLong(0))); }
            catch(RuntimeException ex) { throw new PaymentGatewayException(); }
        }
        Instant cancellation=null;
        if(value.path("cancel_at_period_end").asBoolean(false)) {
            long end=value.path("cancel_at").asLong(0);
            if(end<=0 || end!=item.path("current_period_end").asLong(-1))throw new PaymentGatewayException();
            cancellation=Instant.ofEpochSecond(end);
        }
        return new PaymentSnapshot(id,state,period,cancellation);
    }
    public PaymentSnapshot scheduleCancellation(PaymentCheckout intent,PlanContract contract,String id) {
        var current=snapshot(intent,contract,id);
        if(current.state()!=PaymentSnapshot.State.PAID && current.state()!=PaymentSnapshot.State.PAST_DUE)
            throw new PaymentGatewayException();
        if(current.cancellationEffectiveAt()!=null)return current;
        // Setting this flag is idempotent; it neither cancels immediately nor creates a charge.
        request("POST","subscriptions/"+id,Map.of("cancel_at_period_end","true"),null);
        // A fresh read is authoritative even when an earlier update response was lost.
        var confirmed=snapshot(intent,contract,id);
        if(confirmed.cancellationEffectiveAt()==null)throw new PaymentGatewayException();
        return confirmed;
    }
    private boolean paid(JsonNode invoice,PlanPrice price,String subscriptionId,JsonNode item) {
        var lines=invoice.path("lines");var data=lines.path("data");
        if(!data.isArray() || data.size()!=1 || lines.path("has_more").asBoolean(false))return false;
        var line=data.get(0);
        String priceId=text(item.path("price"),"id");
        return !priceId.isEmpty() && priceId.equals(reference(line.path("pricing").path("price_details").path("price")))
                && line.path("period").path("start").asLong(-1)==item.path("current_period_start").asLong(-2)
                && line.path("period").path("end").asLong(-1)==item.path("current_period_end").asLong(-2)
                && line.path("quantity").asLong(-1)==1 && line.path("amount").asLong(-1)==minorUnits(price)
                && price.currency().equalsIgnoreCase(text(line,"currency"))
                && "paid".equals(text(invoice,"status")) && invoice.path("amount_paid").asLong(-1)==minorUnits(price)
                && invoice.path("total").asLong(-1)==minorUnits(price) && invoice.path("amount_remaining").asLong(-1)==0
                && price.currency().equalsIgnoreCase(text(invoice,"currency"))
                && subscriptionId.equals(reference(invoice.path("parent").path("subscription_details").path("subscription")));
    }
    private HostedCheckout checkout(JsonNode value,PaymentCheckout intent,String expectedId) {
        sandbox(value);String id=text(value,"id");validId(id,"cs_test_");
        if(expectedId!=null && !expectedId.equals(id) || intent.sessionId()!=null && !intent.sessionId().equals(id)
                || !intent.key().toString().equals(text(value.path("metadata"),"molinex_checkout_key"))
                || !intent.key().toString().equals(text(value,"client_reference_id")) || !"subscription".equals(text(value,"mode")))throw new PaymentGatewayException();
        String status=text(value,"status"),url=value.path("url").isTextual()?value.path("url").asText():null;
        if(!Set.of("open","complete","expired").contains(status))throw new PaymentGatewayException();
        if("open".equals(status)) {
            try { var uri=URI.create(url); if(!"https".equals(uri.getScheme()) || !"checkout.stripe.com".equals(uri.getHost()) || uri.getUserInfo()!=null)throw new PaymentGatewayException(); }
            catch(RuntimeException ex) { throw new PaymentGatewayException(); }
        }
        long expiry=value.path("expires_at").asLong(0);if(expiry<=0)throw new PaymentGatewayException();
        return new HostedCheckout(id,url,Instant.ofEpochSecond(expiry),status,reference(value.path("subscription")));
    }
    private JsonNode request(String method,String path,Map<String,String> fields,String key) {
        requireAvailable();
        try {
            var builder=HttpRequest.newBuilder(base.resolve(path)).timeout(Duration.ofSeconds(30))
                    .header("Authorization","Bearer "+properties.getSecretKey()).header("Stripe-Version",StripePaymentProperties.API_VERSION);
            if(key!=null)builder.header("Idempotency-Key",key);
            if("POST".equals(method))builder.header("Content-Type","application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(fields.entrySet().stream().map(e->encode(e.getKey())+"="+encode(e.getValue())).collect(java.util.stream.Collectors.joining("&"))));
            else builder.GET();
            var response=http.send(builder.build(),HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if(response.statusCode()<200 || response.statusCode()>=300)throw new PaymentGatewayException();
            return json.readTree(response.body());
        } catch(InterruptedException ex) { Thread.currentThread().interrupt();throw new PaymentGatewayException(); }
        catch(Exception ex) { throw new PaymentGatewayException(); }
    }
    private void sandbox(JsonNode value) { if(!value.path("livemode").isBoolean() || value.path("livemode").asBoolean())throw new PaymentGatewayException(); }
    private void validId(String value,String prefix) { if(value==null || !value.startsWith(prefix) || !value.matches("[A-Za-z0-9_]{1,255}"))throw new PaymentGatewayException(); }
    private long minorUnits(PlanPrice price) { return price.amount().movePointRight(Currency.getInstance(price.currency()).getDefaultFractionDigits()).longValueExact(); }
    private String encode(String value) { return URLEncoder.encode(value,StandardCharsets.UTF_8); }
    private String text(JsonNode value,String field) { return value.path(field).asText(""); }
    private String reference(JsonNode value) { return value.isTextual()?value.asText():value.path("id").isTextual()?value.path("id").asText():null; }
}
