package com.molinex.platform.commercial;

import com.jayway.jsonpath.JsonPath;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.model.events.SubscriptionStatusChanged;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.shared.SecurityTestRequests;
import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.*;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.WebApplicationContext;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
        "spring.profiles.active=audit","JWT_SECRET="+SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:stripe-checkout;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false","spring.jpa.open-in-view=false","molinex.notifications.url=","molinex.reporting.rebuild-on-startup=false",
        "molinex.payments.stripe.enabled=true","molinex.payments.stripe.secret-key=sk_test_integration_fixture",
        "molinex.payments.stripe.webhook-secret=whsec_integration_fixture",
        "molinex.payments.stripe.success-url=http://localhost:5173/subscriptions?payment=success",
        "molinex.payments.stripe.cancel-url=http://localhost:5173/subscriptions?payment=canceled"
})
@RecordApplicationEvents
class StripeCheckoutIntegrationTests {
    private static final String PASSWORD="TestOwner123!", SECRET="whsec_integration_fixture";
    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    @Autowired PaymentCheckoutStore checkouts;
    @Autowired ApplicationEvents events;
    @MockitoBean SubscriptionPaymentGateway gateway;
    private MockMvc mvc;
    @BeforeEach void setUp() {
        mvc=SecurityTestRequests.anonymous(context);
        doAnswer(call -> session(call.getArgument(0),"open")).when(gateway).create(any(),any());
        doAnswer(call -> session(call.getArgument(0),"open")).when(gateway).retrieve(any(),any());
        doAnswer(call -> session(call.getArgument(0),"expired")).when(gateway).expire(any());
    }

    @Test void checkoutUsesTheServerContractAndRetriesReuseTheSameDurableIntent() throws Exception {
        var owner=register();long id=subscription(owner);
        mvc.perform(auth(post(checkoutRoute(id)),owner.token())).andExpect(status().isCreated())
                .andExpect(jsonPath("$.sessionId").isNotEmpty()).andExpect(jsonPath("$.url").isNotEmpty());
        var intent=checkouts.find(owner.mill(),id).orElseThrow();
        mvc.perform(auth(post(checkoutRoute(id)),owner.token())).andExpect(status().isCreated());
        verify(gateway,times(1)).create(argThat(c->c.key().equals(intent.key())),argThat(c->c.price().amount().intValueExact()==99));
        assertEquals(1,jdbc.queryForObject("select count(*) from subscription_checkouts where subscription_id=?",Integer.class,id));
        assertEquals("PENDING_PAYMENT",state(id));
        request(post(checkoutRoute(id)),owner.token(),"{\"amount\":1,\"successUrl\":\"https://outside.test\"}",400);
        assertTrue(MillContext.current().isEmpty());
    }

    @Test void timeoutRollsBackTheSessionBindingButPreservesItsIdempotencyIntent() throws Exception {
        var owner=register();long id=subscription(owner);
        doThrow(new PaymentGatewayException()).when(gateway).create(any(),any());
        mvc.perform(auth(post(checkoutRoute(id)),owner.token()).header("Accept-Language","es"))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("PAYMENT_UNAVAILABLE"));
        var intent=checkouts.find(owner.mill(),id).orElseThrow();assertNull(intent.sessionId());
        doAnswer(call->session(call.getArgument(0),"open")).when(gateway).create(any(),any());
        mvc.perform(auth(post(checkoutRoute(id)),owner.token())).andExpect(status().isCreated());
        assertEquals(intent.key(),checkouts.find(owner.mill(),id).orElseThrow().key());
        verify(gateway,times(2)).create(argThat(c->c.key().equals(intent.key())),any());
    }

    @Test void checkoutIsRestrictedToTheSelectedMillAdministrator() throws Exception {
        var a=register();var b=register();long id=subscription(a);
        mvc.perform(post(checkoutRoute(id))).andExpect(status().isUnauthorized());
        mvc.perform(auth(post(checkoutRoute(id)),b.token())).andExpect(status().isNotFound());
        for(String role:List.of("OPERATOR","TECHNICIAN")) {
            String email=UUID.randomUUID()+"@staff.test";
            request(post("/api/v1/users"),a.token(),"{\"email\":\""+email+"\",\"password\":\""+PASSWORD+"\",\"fullName\":\"Staff\",\"role\":\""+role+"\"}",201);
            mvc.perform(auth(post(checkoutRoute(id)),login(email,a.mill()))).andExpect(status().isForbidden());
        }
        verifyNoInteractions(gateway);
    }

    @Test void authenticatedPaidNotificationActivatesOnlyItsOwnerAndDuplicatesDoNotReplayChanges() throws Exception {
        var a=register();var b=register();long id=subscription(a);var intent=checkout(a,id);
        completedAndPaid();
        String event=notification("evt_paid_"+id,"checkout.session.completed",intent);
        webhook(event,200);webhook(event,200);
        assertEquals("ACTIVE",state(id));assertEquals(1,receipts(intent));
        assertEquals(1,events.stream(SubscriptionStatusChanged.class).count());
        mvc.perform(auth(get("/api/v1/subscriptions/current"),a.token())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(auth(get("/api/v1/subscriptions/"+id),b.token())).andExpect(status().isNotFound());
        assertTrue(MillContext.current().isEmpty());
    }

    @Test void invoiceArrivingBeforeCheckoutBindingIsRetriedWithoutLosingTheEvent() throws Exception {
        var owner=register();long id=subscription(owner);
        doThrow(new PaymentGatewayException()).when(gateway).create(any(),any());
        mvc.perform(auth(post(checkoutRoute(id)),owner.token())).andExpect(status().isServiceUnavailable());
        var intent=checkouts.find(owner.mill(),id).orElseThrow();completedAndPaid();
        String invoice=notification("evt_invoice_"+id,"invoice.paid",intent);
        webhook(invoice,503);assertEquals(0,receipts(intent));assertEquals("PENDING_PAYMENT",state(id));
        webhook(notification("evt_checkout_"+id,"checkout.session.completed",intent),200);
        webhook(invoice,200);assertEquals("ACTIVE",state(id));assertEquals(2,receipts(intent));
    }

    @Test void failedPaymentStaysPendingAndExpiredCheckoutReleasesTheCurrentSubscriptionSlot() throws Exception {
        var owner=register();long id=subscription(owner);var intent=checkout(owner,id);
        doAnswer(call->session(call.getArgument(0),"complete")).when(gateway).retrieve(any(),any());
        doReturn(new PaymentSnapshot("sub_"+id,PaymentSnapshot.State.PENDING,null)).when(gateway).snapshot(any(),any(),any());
        webhook(notification("evt_declined_"+id,"checkout.session.completed",intent),200);
        assertEquals("PENDING_PAYMENT",state(id));
        doAnswer(call->session(call.getArgument(0),"expired")).when(gateway).retrieve(any(),any());
        webhook(notification("evt_expired_"+id,"checkout.session.expired",intent),200);
        assertEquals("EXPIRED",state(id));assertNotEquals(id,subscription(owner));
    }

    @Test void renewalAndOutOfOrderEventsUseCurrentProviderStateAndPreserveFirstActivation() throws Exception {
        var owner=register();long id=subscription(owner);var intent=checkout(owner,id);completedAndPaid();
        webhook(notification("evt_first_"+id,"checkout.session.completed",intent),200);
        var activated=jdbc.queryForObject("select activated_at from subscriptions where id=?",java.sql.Timestamp.class,id);
        doReturn(new PaymentSnapshot("sub_"+id,PaymentSnapshot.State.PAST_DUE,null)).when(gateway).snapshot(any(),any(),any());
        webhook(notification("evt_failed_"+id,"invoice.payment_failed",intent),200);assertEquals("PAST_DUE",state(id));
        doReturn(new PaymentSnapshot("sub_"+id,PaymentSnapshot.State.PAID,
                new SubscriptionPeriod(providerTime().minusSeconds(20),providerTime().plusSeconds(172800)))).when(gateway).snapshot(any(),any(),any());
        webhook(notification("evt_renewal_"+id,"invoice.paid",intent),200);assertEquals("ACTIVE",state(id));
        // An older failed invoice notification must not overwrite the provider's current paid state.
        webhook(notification("evt_old_failed_"+id,"invoice.payment_failed",intent),200);assertEquals("ACTIVE",state(id));
        assertEquals(activated,jdbc.queryForObject("select activated_at from subscriptions where id=?",java.sql.Timestamp.class,id));
    }

    @Test void confirmedTerminationCannotBeReactivatedByALatePaymentNotification() throws Exception {
        var owner=register();long id=subscription(owner);var intent=checkout(owner,id);completedAndPaid();
        webhook(notification("evt_start_"+id,"checkout.session.completed",intent),200);
        doReturn(new PaymentSnapshot("sub_"+id,PaymentSnapshot.State.CANCELED,null)).when(gateway).snapshot(any(),any(),any());
        webhook(notification("evt_end_"+id,"customer.subscription.deleted",intent),200);assertEquals("CANCELED",state(id));
        webhook(notification("evt_late_"+id,"invoice.paid",intent),200);assertEquals("CANCELED",state(id));
    }

    @Test void pendingCancellationExpiresTheProviderLinkAndRefusesAlreadyCompletedCheckout() throws Exception {
        var owner=register();long id=subscription(owner);checkout(owner,id);
        mvc.perform(auth(delete("/api/v1/subscriptions/"+id),owner.token())).andExpect(status().isNoContent());
        assertEquals("CANCELED",state(id));verify(gateway).expire(any());
        long second=subscription(owner);checkout(owner,second);
        doAnswer(call->session(call.getArgument(0),"complete")).when(gateway).retrieve(any(),any());
        mvc.perform(auth(delete("/api/v1/subscriptions/"+second),owner.token())).andExpect(status().isUnprocessableEntity());
        assertEquals("PENDING_PAYMENT",state(second));
    }

    @Test void invalidSignaturesNeverWriteAndAReceiptFailureRollsBackTheSubscriptionUpdate() throws Exception {
        var owner=register();long id=subscription(owner);var intent=checkout(owner,id);completedAndPaid();
        String event=notification("evt_rollback_"+id,"checkout.session.completed",intent);
        mvc.perform(post("/api/v1/payments/stripe/webhook").contentType(MediaType.APPLICATION_JSON).content(event)
                .header("Stripe-Signature","t=1,v1=forged")).andExpect(status().isBadRequest());
        assertEquals("PENDING_PAYMENT",state(id));assertEquals(0,receipts(intent));
        jdbc.execute("alter table payment_event_receipts add constraint test_receipt_failure check(event_id <> 'evt_rollback_"+id+"')");
        try { webhook(event,503);assertEquals("PENDING_PAYMENT",state(id));assertEquals(0,receipts(intent)); }
        finally { jdbc.execute("alter table payment_event_receipts drop constraint test_receipt_failure"); }
        webhook(event,200);assertEquals("ACTIVE",state(id));assertEquals(1,receipts(intent));
    }

    @Test void simultaneousDeliveriesCommitOneReceiptAndOneStateTransition() throws Exception {
        var owner=register();long id=subscription(owner);var intent=checkout(owner,id);completedAndPaid();
        String event=notification("evt_concurrent_"+id,"checkout.session.completed",intent),signature=sign(event);var start=new CountDownLatch(1);
        try(var executor=Executors.newFixedThreadPool(2)) {
            Callable<Integer> task=()-> {assertTrue(start.await(10,TimeUnit.SECONDS));return mvc.perform(post("/api/v1/payments/stripe/webhook")
                    .contentType(MediaType.APPLICATION_JSON).content(event).header("Stripe-Signature",signature)).andReturn().getResponse().getStatus();};
            var first=executor.submit(task);var second=executor.submit(task);start.countDown();
            assertEquals(200,first.get(20,TimeUnit.SECONDS));assertEquals(200,second.get(20,TimeUnit.SECONDS));
        }
        assertEquals(1,receipts(intent));assertEquals("ACTIVE",state(id));
    }

    @Test void paidCancellationKeepsPaidAccessAndRepeatedRequestsKeepOneSchedule() throws Exception {
        var owner=register();long id=subscription(owner);var intent=checkout(owner,id);completedAndPaid();
        webhook(notification("evt_paid_cancel_"+id,"checkout.session.completed",intent),200);
        var period=storedPeriod(id);
        doReturn(new PaymentSnapshot("sub_"+id,PaymentSnapshot.State.PAID,period,period.end())).when(gateway).scheduleCancellation(any(),any(),any());
        for(int retry=0;retry<2;retry++)mvc.perform(auth(put(cancellationRoute(id)),owner.token()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.cancellationScheduled").value(true))
                .andExpect(jsonPath("$.cancellationEffectiveAt").value(period.end().toString()));
        mvc.perform(auth(get("/api/v1/production-records"),owner.token())).andExpect(status().isOk());
        assertEquals(1,events.stream(com.molinex.platform.commercial.domain.model.events.SubscriptionCancellationChanged.class).count());
        assertEquals(1,jdbc.queryForObject("select current_slot from subscriptions where id=?",Integer.class,id));
        assertEquals(period,storedPeriod(id));
    }
    @Test void failedPaidCancellationLeavesTheLocalScheduleUnchangedAndCanBeRetried() throws Exception {
        var owner=register();long id=subscription(owner);var intent=checkout(owner,id);completedAndPaid();
        webhook(notification("evt_paid_failure_"+id,"checkout.session.completed",intent),200);
        doThrow(new PaymentGatewayException()).when(gateway).scheduleCancellation(any(),any(),any());
        mvc.perform(auth(put(cancellationRoute(id)),owner.token()).header("Accept-Language","es"))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("PAYMENT_UNAVAILABLE"));
        assertNull(jdbc.queryForObject("select cancellation_effective_at from subscriptions where id=?",java.sql.Timestamp.class,id));
        assertEquals("ACTIVE",state(id));
        var period=storedPeriod(id);
        doReturn(new PaymentSnapshot("sub_"+id,PaymentSnapshot.State.PAID,period,period.end())).when(gateway).scheduleCancellation(any(),any(),any());
        mvc.perform(auth(put(cancellationRoute(id)),owner.token())).andExpect(status().isOk()).andExpect(jsonPath("$.cancellationScheduled").value(true));
    }
    @Test void paidCancellationRequiresItsMillAdministratorAndRejectsClientControlledDates() throws Exception {
        var owner=register();var foreign=register();long id=subscription(owner);var intent=checkout(owner,id);completedAndPaid();
        webhook(notification("evt_paid_scope_"+id,"checkout.session.completed",intent),200);clearInvocations(gateway);
        mvc.perform(put(cancellationRoute(id))).andExpect(status().isUnauthorized());
        mvc.perform(auth(put(cancellationRoute(id)),foreign.token())).andExpect(status().isNotFound());
        String email=UUID.randomUUID()+"@operator.test";
        request(post("/api/v1/users"),owner.token(),"{\"email\":\""+email+"\",\"password\":\""+PASSWORD+"\",\"fullName\":\"Operator\",\"role\":\"OPERATOR\"}",201);
        mvc.perform(auth(put(cancellationRoute(id)),login(email,owner.mill()))).andExpect(status().isForbidden());
        for(String body:List.of("{\"effectiveAt\":\"2099-01-01T00:00:00Z\"}","{\"status\":\"CANCELED\"}","{\"millId\":1}"))request(put(cancellationRoute(id)),owner.token(),body,400);
        verifyNoInteractions(gateway);
    }
    @Test void anUnpaidSubscriptionCannotUseThePaidCancellationEndpoint() throws Exception {
        var owner=register();long id=subscription(owner);
        mvc.perform(auth(put(cancellationRoute(id)),owner.token()).header("Accept-Language","es"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.details").value(org.hamcrest.Matchers.containsString("pagada")));
        assertEquals("PENDING_PAYMENT",state(id));verifyNoInteractions(gateway);
    }
    @Test void providerScheduleAndFinalTerminationAreReflectedBySignedNotifications() throws Exception {
        var owner=register();long id=subscription(owner);var intent=checkout(owner,id);completedAndPaid();
        webhook(notification("evt_schedule_paid_"+id,"checkout.session.completed",intent),200);
        var period=storedPeriod(id);
        doReturn(new PaymentSnapshot("sub_"+id,PaymentSnapshot.State.PAID,period,period.end())).when(gateway).snapshot(any(),any(),any());
        webhook(notification("evt_scheduled_"+id,"customer.subscription.updated",intent),200);
        mvc.perform(auth(get("/api/v1/subscriptions/"+id),owner.token())).andExpect(status().isOk()).andExpect(jsonPath("$.cancellationScheduled").value(true));
        doReturn(new PaymentSnapshot("sub_"+id,PaymentSnapshot.State.CANCELED,null)).when(gateway).snapshot(any(),any(),any());
        webhook(notification("evt_cancelled_"+id,"customer.subscription.deleted",intent),200);
        mvc.perform(auth(get("/api/v1/subscriptions/"+id),owner.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED")).andExpect(jsonPath("$.cancellationScheduled").value(false));
        mvc.perform(auth(get("/api/v1/production-records"),owner.token())).andExpect(status().isForbidden());
    }
    @Test void aLocalCancellationSaveFailureRollsBackAndARetryReconcilesTheProviderResult() throws Exception {
        var owner=register();long id=subscription(owner);var intent=checkout(owner,id);completedAndPaid();
        webhook(notification("evt_save_paid_"+id,"checkout.session.completed",intent),200);
        var period=storedPeriod(id);
        doReturn(new PaymentSnapshot("sub_"+id,PaymentSnapshot.State.PAID,period,period.end())).when(gateway).scheduleCancellation(any(),any(),any());
        jdbc.execute("alter table subscriptions add constraint test_schedule_save check(id<>"+id+" or cancellation_effective_at is null)");
        try {
            mvc.perform(auth(put(cancellationRoute(id)),owner.token())).andExpect(status().isConflict());
            assertNull(jdbc.queryForObject("select cancellation_effective_at from subscriptions where id=?",java.sql.Timestamp.class,id));
        } finally { jdbc.execute("alter table subscriptions drop constraint test_schedule_save"); }
        mvc.perform(auth(put(cancellationRoute(id)),owner.token())).andExpect(status().isOk()).andExpect(jsonPath("$.cancellationScheduled").value(true));
    }
    private String cancellationRoute(long id){return "/api/v1/subscriptions/"+id+"/cancellation";}
    private SubscriptionPeriod storedPeriod(long id){return new SubscriptionPeriod(
            jdbc.queryForObject("select period_start from subscriptions where id=?",java.sql.Timestamp.class,id).toInstant(),
            jdbc.queryForObject("select period_end from subscriptions where id=?",java.sql.Timestamp.class,id).toInstant());}

    private void completedAndPaid() {
        doAnswer(call->session(call.getArgument(0),"complete")).when(gateway).retrieve(any(),any());
        doAnswer(call->{ PaymentCheckout intent=call.getArgument(0);
            return new PaymentSnapshot("sub_"+intent.subscriptionId(),PaymentSnapshot.State.PAID,
                    new SubscriptionPeriod(providerTime().minusSeconds(60),providerTime().plusSeconds(86400))); }).when(gateway).snapshot(any(),any(),any());
    }
    private Instant providerTime() { return Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS); }
    private HostedCheckout session(PaymentCheckout intent,String state) { return new HostedCheckout("cs_test_"+intent.subscriptionId(),
            "https://checkout.stripe.com/c/pay/cs_test_"+intent.subscriptionId(),Instant.now().plusSeconds(86400),state,
            "complete".equals(state)?"sub_"+intent.subscriptionId():null); }
    private PaymentCheckout checkout(Owner owner,long id) throws Exception {
        mvc.perform(auth(post(checkoutRoute(id)),owner.token())).andExpect(status().isCreated());return checkouts.find(owner.mill(),id).orElseThrow();
    }
    private String notification(String id,String type,PaymentCheckout intent) {
        String object=type.startsWith("invoice.")?"{\"id\":\"in_fixture\",\"parent\":{\"subscription_details\":{\"subscription\":\"sub_"+intent.subscriptionId()+"\",\"metadata\":{\"molinex_checkout_key\":\""+intent.key()+"\"}}}}":
                "{\"id\":\""+(type.startsWith("checkout.")?"cs_test_":"sub_")+intent.subscriptionId()+"\",\"metadata\":{\"molinex_checkout_key\":\""+intent.key()+"\"}}";
        return "{\"id\":\""+id+"\",\"type\":\""+type+"\",\"api_version\":\"2025-06-30.basil\",\"livemode\":false,\"data\":{\"object\":"+object+"}}";
    }
    private void webhook(String body,int status) throws Exception {
        mvc.perform(post("/api/v1/payments/stripe/webhook").contentType(MediaType.APPLICATION_JSON).content(body)
                .header("Stripe-Signature",sign(body))).andExpect(status().is(status));
    }
    private String sign(String body) throws Exception {
        long now=Instant.now().getEpochSecond();var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
        return "t="+now+",v1="+HexFormat.of().formatHex(mac.doFinal((now+"."+body).getBytes(StandardCharsets.UTF_8)));
    }
    private String state(long id) { return jdbc.queryForObject("select status from subscriptions where id=?",String.class,id); }
    private int receipts(PaymentCheckout intent) { return jdbc.queryForObject("select count(*) from payment_event_receipts where correlation_key=?",Integer.class,intent.key().toString()); }
    private String checkoutRoute(long id) { return "/api/v1/subscriptions/"+id+"/checkout"; }
    private long subscription(Owner owner) throws Exception {
        String body=request(post("/api/v1/subscriptions"),owner.token(),"{\"planCode\":\"BASIC\"}",201);return ((Number)JsonPath.read(body,"$.id")).longValue();
    }
    private Owner register() throws Exception {
        String email=UUID.randomUUID()+"@owner.test";
        String body= SecurityTestRequests.provisionOwner(context,email,PASSWORD,"Test Owner","Test Mill","Test Company");
        long mill=((Number)JsonPath.read(body,"$.millId")).longValue();return new Owner(mill,login(email,mill));
    }
    private String login(String email,long mill) throws Exception { return JsonPath.read(request(post("/api/v1/tokens"),null,
            "{\"email\":\""+email+"\",\"password\":\""+PASSWORD+"\",\"millId\":"+mill+"}",201),"$.token"); }
    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request,String token) {return token==null?request:request.header("Authorization","Bearer "+token);}
    private String request(MockHttpServletRequestBuilder request,String token,String body,int status) throws Exception {
        return mvc.perform(auth(request,token).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().is(status)).andReturn().getResponse().getContentAsString();
    }
    private record Owner(long mill,String token) {}
}
