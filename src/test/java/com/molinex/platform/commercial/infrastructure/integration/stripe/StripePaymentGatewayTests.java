package com.molinex.platform.commercial.infrastructure.integration.stripe;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import tools.jackson.databind.json.JsonMapper;
import java.net.*;
import java.net.http.HttpClient;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class StripePaymentGatewayTests {
    private HttpServer server;
    private StripeSubscriptionPaymentGateway gateway;
    private StripePaymentProperties properties;
    private final PaymentCheckout intent=PaymentCheckout.intent(2,3);
    private final PlanContract contract=new PlanContract(PlanCode.BASIC,new PlanPrice(new BigDecimal("99.00"),"PEN",BillingPeriod.MONTHLY),Set.of(PlanFeature.PRODUCTION_RECORDS));
    private String response;private int status=200;private long responseDelayMillis;private String form,version,key,cancellationForm;private boolean confirmCancellation;private final AtomicInteger calls=new AtomicInteger();
    @BeforeEach void setUp() throws Exception {
        properties=StripeWebhookVerifierTests.configured();
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/v1/",exchange->{
            calls.incrementAndGet();form=new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
            version=exchange.getRequestHeaders().getFirst("Stripe-Version");key=exchange.getRequestHeaders().getFirst("Idempotency-Key");
            if("POST".equals(exchange.getRequestMethod()) && exchange.getRequestURI().getPath().startsWith("/v1/subscriptions/")) {
                cancellationForm=form;
                if(confirmCancellation) {
                    long end=new JsonMapper().readTree(response).path("items").path("data").get(0).path("current_period_end").asLong();
                    response=response.replace("\"cancel_at_period_end\":false","\"cancel_at_period_end\":true,\"cancel_at\":"+end);
                }
            }
            try { Thread.sleep(responseDelayMillis); }
            catch(InterruptedException ex) { Thread.currentThread().interrupt();exchange.close();return; }
            byte[] body=response.getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(status,body.length);exchange.getResponseBody().write(body);exchange.close();
        });server.start();
        gateway=new StripeSubscriptionPaymentGateway(properties,new JsonMapper(),HttpClient.newHttpClient(),URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/v1/"));
        response=checkout();
    }
    @AfterEach void tearDown() { if(server!=null)server.stop(0); }
    @Test void createsRecurringCardCheckoutUsingServerMinorUnitsAndDurableIdempotencyKey() {
        var result=gateway.create(intent,contract);assertEquals("cs_test_fixture",result.id());
        var values=parse(form);
        assertEquals("9900",values.get("line_items[0][price_data][unit_amount]"));
        assertEquals("pen",values.get("line_items[0][price_data][currency]"));
        assertEquals("month",values.get("line_items[0][price_data][recurring][interval]"));
        assertEquals("1",values.get("line_items[0][quantity]"));assertEquals("card",values.get("payment_method_types[0]"));
        assertEquals("subscription",values.get("mode"));
        assertEquals(intent.key().toString(),values.get("subscription_data[metadata][molinex_checkout_key]"));
        assertEquals(StripePaymentProperties.API_VERSION,version);assertEquals("molinex-checkout-"+intent.key(),key);
        String first=form;gateway.create(intent,contract);assertEquals(first,form);assertEquals("molinex-checkout-"+intent.key(),key);
    }
    @Test void sessionMustMatchTheLocalCorrelationAndExistingProviderBinding() {
        response=checkout().replace(intent.key().toString(),UUID.randomUUID().toString());
        assertThrows(PaymentGatewayException.class,()->gateway.retrieve(intent,"cs_test_fixture"));
        response=checkout();
        var bound=new PaymentCheckout(intent.key(),2,3,intent.createdAt(),"cs_test_other",null,null);
        assertThrows(PaymentGatewayException.class,()->gateway.retrieve(bound,"cs_test_fixture"));
    }
    @Test void slowProviderResponseCanCompleteWithoutLosingCheckoutCorrelation() {
        responseDelayMillis=4500;
        var result=gateway.create(intent,contract);
        assertEquals("cs_test_fixture",result.id());
        assertEquals("molinex-checkout-"+intent.key(),key);
        assertEquals(1,calls.get());
    }
    @Test void onlyTheExactPaidInvoiceAndCurrentItemPeriodGrantAccess() {
        response=subscription("active","paid",9900,"pen");
        var paid=gateway.snapshot(intent,contract,"sub_fixture");assertEquals(PaymentSnapshot.State.PAID,paid.state());
        assertTrue(paid.period().contains(Instant.now()));
        long start=new JsonMapper().readTree(response).path("items").path("data").get(0).path("current_period_start").asLong();
        response=response.replace("\"period\":{\"start\":"+start,"\"period\":{\"start\":"+(start-86400));
        assertNotEquals(PaymentSnapshot.State.PAID,gateway.snapshot(intent,contract,"sub_fixture").state(),"An older paid period cannot unlock a new one");
        response=subscription("active","open",0,"pen");
        assertEquals(PaymentSnapshot.State.PAST_DUE,gateway.snapshot(intent,contract,"sub_fixture").state());
        response=subscription("incomplete","open",0,"pen");
        assertEquals(PaymentSnapshot.State.PENDING,gateway.snapshot(intent,contract,"sub_fixture").state());
    }
    @Test void forgedPricesCurrenciesAndQuantitiesAreRejected() {
        for(String invalid:List.of(subscription("active","paid",9900,"usd"),
                subscription("active","paid",9900,"pen").replace("\"unit_amount\":9900","\"unit_amount\":1"),
                subscription("active","paid",9900,"pen").replace("\"quantity\":1","\"quantity\":2"))) {
            response=invalid;assertThrows(PaymentGatewayException.class,()->gateway.snapshot(intent,contract,"sub_fixture"));
        }
        response=subscription("active","paid",1,"pen");
        assertNotEquals(PaymentSnapshot.State.PAID,gateway.snapshot(intent,contract,"sub_fixture").state());
    }
    @Test void cancellationStopsRenewalOnlyAndReadsFreshConfirmation() {
        response=subscription("active","paid",9900,"pen").replace("\"items\":","\"cancel_at_period_end\":false,\"items\":");
        confirmCancellation=true;
        var result=gateway.scheduleCancellation(intent,contract,"sub_fixture");
        assertEquals(PaymentSnapshot.State.PAID,result.state());
        assertEquals(result.period().end(),result.cancellationEffectiveAt());
        assertEquals(Map.of("cancel_at_period_end","true"),parse(cancellationForm));
        assertEquals(StripePaymentProperties.API_VERSION,version);assertEquals(3,calls.get());
        gateway.scheduleCancellation(intent,contract,"sub_fixture");assertEquals(4,calls.get());
    }
    @Test void unconfirmedCancellationIsNotReportedAsScheduled() {
        response=subscription("active","paid",9900,"pen").replace("\"items\":","\"cancel_at_period_end\":false,\"items\":");
        assertThrows(PaymentGatewayException.class,()->gateway.scheduleCancellation(intent,contract,"sub_fixture"));
    }
    @Test void liveObjectsAndUnsafeCheckoutUrlsAreRejected() {
        response=checkout().replace("\"livemode\":false","\"livemode\":true");
        assertThrows(PaymentGatewayException.class,()->gateway.create(intent,contract));
        response=checkout().replace("checkout.stripe.com","outside.example.test");
        assertThrows(PaymentGatewayException.class,()->gateway.create(intent,contract));
    }
    @Test void disabledAndFailedProviderCallsNeverReturnASimulatedSuccessOrLeakTheProviderBody() {
        properties.setEnabled(false);assertThrows(PaymentGatewayException.class,()->gateway.create(intent,contract));assertEquals(0,calls.get());
        properties.setEnabled(true);status=500;response="private provider response";
        var error=assertThrows(PaymentGatewayException.class,()->gateway.create(intent,contract));
        assertEquals("error.payment-unavailable.message",error.getMessage());assertNull(error.getCause());
    }
    private String checkout() { return "{\"id\":\"cs_test_fixture\",\"livemode\":false,\"mode\":\"subscription\",\"status\":\"open\",\"subscription\":null,\"url\":\"https://checkout.stripe.com/c/pay/cs_test_fixture\",\"expires_at\":1999999999,\"client_reference_id\":\""+intent.key()+"\",\"metadata\":{\"molinex_checkout_key\":\""+intent.key()+"\"}}"; }
    private String subscription(String state,String invoiceStatus,long paid,String currency) {
        long start=Instant.now().minusSeconds(100).getEpochSecond(),end=start+86400;
        return """
            {"id":"sub_fixture","livemode":false,"status":"%s","metadata":{"molinex_checkout_key":"%s"},
             "items":{"has_more":false,"data":[{"quantity":1,"current_period_start":%d,"current_period_end":%d,
                "price":{"id":"price_fixture","unit_amount":9900,"currency":"%s","recurring":{"interval":"month","interval_count":1}}}]},
             "latest_invoice":{"status":"%s","amount_paid":%d,"total":9900,"amount_remaining":0,"currency":"pen",
                "parent":{"subscription_details":{"subscription":"sub_fixture"}},
                "lines":{"has_more":false,"data":[{"amount":9900,"currency":"pen","quantity":1,"period":{"start":%d,"end":%d},
                    "pricing":{"price_details":{"price":"price_fixture"}}}]}}}
            """.formatted(state,intent.key(),start,end,currency,invoiceStatus,paid,start,end);
    }
    private Map<String,String> parse(String encoded) {
        var result=new HashMap<String,String>();for(String pair:encoded.split("&")) {
            var parts=pair.split("=",2);result.put(URLDecoder.decode(parts[0],StandardCharsets.UTF_8),URLDecoder.decode(parts[1],StandardCharsets.UTF_8));
        }return result;
    }
}
