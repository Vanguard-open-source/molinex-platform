package com.molinex.platform.commercial;

import com.jayway.jsonpath.JsonPath;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.events.*;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.SubscriptionRepository;
import com.molinex.platform.shared.SecurityTestRequests;
import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.event.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// These sample amounts are disposable test fixtures, not Molinex business tariffs.
@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:subscriptions;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false", "spring.jpa.open-in-view=false",
        "molinex.notifications.url=", "molinex.reporting.rebuild-on-startup=false",
        "molinex.commercial.prices.basic.amount=49.90", "molinex.commercial.prices.basic.currency=PEN",
        "molinex.commercial.prices.basic.billing-period=MONTHLY",
        "molinex.commercial.prices.professional.amount=99.50", "molinex.commercial.prices.professional.currency=PEN",
        "molinex.commercial.prices.professional.billing-period=MONTHLY"
})
@RecordApplicationEvents
class SubscriptionIntegrationTests {
    private static final String PASSWORD = "TestOwner123!";
    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    @Autowired SubscriptionRepository subscriptions;
    @Autowired TransactionTemplate transactions;
    @Autowired ApplicationEvents events;
    private MockMvc mvc;
    @BeforeEach void setUp() { mvc = SecurityTestRequests.anonymous(context); }

    @Test void ownerRequestsAPendingSubscriptionWithServerTermsAndNoPaidAccess() throws Exception {
        var owner = register();
        mvc.perform(get("/api/v1/plans/BASIC").header("Accept-Language", "es"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.price.amount").value(49.90))
                .andExpect(jsonPath("$.price.currency").value("PEN")).andExpect(jsonPath("$.quotationRequired").value(false));
        long id = create(owner, "BASIC");
        mvc.perform(auth(get("/api/v1/subscriptions/current"), owner.token()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.millId").value(owner.millId())).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.price.amount").value(49.90)).andExpect(jsonPath("$.activatedAt").isEmpty())
                .andExpect(jsonPath("$.periodEnd").isEmpty()).andExpect(jsonPath("$.features.length()").value(9));
        try (var scope = MillContext.open(owner.millId())) {
            var loaded = subscriptions.findById(new SubscriptionId(id)).orElseThrow();
            assertFalse(loaded.grantsAccessAt(Instant.now())); assertTrue(loaded.domainEvents().isEmpty());
            subscriptions.save(loaded);
            assertEquals(1, events.stream(SubscriptionRequested.class).count());
            assertEquals(owner.millId(), events.stream(SubscriptionRequested.class).findFirst().orElseThrow().millId());
            assertEquals(0, events.stream(SubscriptionStatusChanged.class).count());
        }
        mvc.perform(auth(get("/api/v1/subscriptions"), owner.token())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(auth(put("/api/v1/subscriptions/" + id), owner.token()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ACTIVE\"}")).andExpect(status().isMethodNotAllowed());
        assertTrue(MillContext.current().isEmpty());
    }

    @Test void cancelingPendingKeepsHistoryAndAllowsAnotherCurrentSubscription() throws Exception {
        var owner = register(); long first = create(owner, "BASIC");
        request(post("/api/v1/subscriptions"), owner.token(), "{\"planCode\":\"PROFESSIONAL\"}", 409);
        mvc.perform(auth(delete("/api/v1/subscriptions/" + first), owner.token())).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/v1/subscriptions/current"), owner.token())).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/v1/subscriptions/" + first), owner.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED")).andExpect(jsonPath("$.endedAt").isNotEmpty());
        long second = create(owner, "PROFESSIONAL"); assertNotEquals(first, second);
        mvc.perform(auth(delete("/api/v1/subscriptions/" + second), owner.token())).andExpect(status().isNoContent());
        long third = create(owner, "BASIC");
        mvc.perform(auth(get("/api/v1/subscriptions"), owner.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3)).andExpect(jsonPath("$[0].id").value(third))
                .andExpect(jsonPath("$[1].price.amount").value(99.50)).andExpect(jsonPath("$[2].price.amount").value(49.90));
        assertEquals(1, jdbc.queryForObject("select count(*) from subscriptions where mill_id=? and current_slot=1", Integer.class, owner.millId()));
    }

    @Test void clientCannotSupplyPricesOwnershipBenefitsOrPaymentState() throws Exception {
        var owner = register();
        for (String field : List.of("amount", "price", "currency", "millId", "status", "features", "externalReference", "requestedAt", "cancellationScheduled", "cancellationEffectiveAt"))
            request(post("/api/v1/subscriptions"), owner.token(), "{\"planCode\":\"BASIC\",\"" + field + "\":\"tampered\"}", 400);
        for (String invalid : List.of("{}", "{\"planCode\":null}", "{\"planCode\":\"UNKNOWN\"}", "{"))
            request(post("/api/v1/subscriptions"), owner.token(), invalid, 400);
        assertEquals(0, jdbc.queryForObject("select count(*) from subscriptions where mill_id=?", Integer.class, owner.millId()));
    }

    @Test void otherMillsCannotReadCancelOrOverrideOwnershipThroughHeaders() throws Exception {
        var a = register(); var b = register(); long id = create(a, "BASIC");
        mvc.perform(auth(get("/api/v1/subscriptions/" + id), b.token())).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/v1/subscriptions/" + id), b.token())).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/v1/subscriptions/current"), b.token())).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/v1/subscriptions"), b.token())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(auth(get("/api/v1/subscriptions/current"), a.token()).header("X-Mill-Id", b.millId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        long other = create(b, "PROFESSIONAL"); assertNotEquals(id, other);
        mvc.perform(auth(get("/api/v1/subscriptions/current"), b.token())).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(other));
        assertTrue(MillContext.current().isEmpty());
    }

    @Test void onlySelectedMillAdministratorsCanManageSubscriptions() throws Exception {
        var owner = register(); long id = create(owner, "BASIC");
        mvc.perform(get("/api/v1/subscriptions/current")).andExpect(status().isUnauthorized());
        for (String role : List.of("OPERATOR", "TECHNICIAN")) {
            String email = UUID.randomUUID() + "@staff.test";
            request(post("/api/v1/users"), owner.token(), "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD
                    + "\",\"fullName\":\"Test Staff\",\"role\":\"" + role + "\"}", 201);
            String token = login(email, owner.millId());
            mvc.perform(auth(get("/api/v1/subscriptions/current"), token)).andExpect(status().isForbidden());
            request(post("/api/v1/subscriptions"), token, "{\"planCode\":\"BASIC\"}", 403);
            mvc.perform(auth(delete("/api/v1/subscriptions/" + id), token)).andExpect(status().isForbidden());
        }
        request(post("/api/v1/mills"), owner.token(), "{\"name\":\"Second mill\",\"companyName\":\"Test Company\"}", 201);
        String identity = login(owner.email(), null);
        mvc.perform(auth(get("/api/v1/subscriptions/current"), identity)).andExpect(status().isForbidden());
        request(post("/api/v1/subscriptions"), identity, "{\"planCode\":\"BASIC\"}", 403);
    }

    @Test void paidSubscriptionCannotBeLocallyCanceledThroughThePendingOnlyEndpoint() throws Exception {
        var owner = register(); long id = create(owner, "BASIC");
        try (var scope = MillContext.open(owner.millId())) {
            transactions.executeWithoutResult(tx -> {
                var subscription = subscriptions.findById(new SubscriptionId(id)).orElseThrow();
                Instant confirmed = Instant.now();
                subscription.activate(new ExternalSubscriptionReference("sub_fixture_" + id),
                        new SubscriptionPeriod(confirmed.minusSeconds(1), confirmed.plusSeconds(86400)), confirmed);
                subscriptions.save(subscription);
            });
        }
        mvc.perform(auth(delete("/api/v1/subscriptions/" + id), owner.token())).andExpect(status().isUnprocessableEntity());
        mvc.perform(auth(get("/api/v1/subscriptions/current"), owner.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE")).andExpect(jsonPath("$.activatedAt").isNotEmpty());
        assertEquals(1, events.stream(SubscriptionStatusChanged.class).count());
    }

    @Test void repositoryRejectsForeignOwnershipAndRollbackDoesNotReleaseTheCurrentSlot() throws Exception {
        var owner = register(); long id = create(owner, "BASIC"); var other = register();
        try (var scope = MillContext.open(owner.millId())) {
            transactions.executeWithoutResult(tx -> {
                var subscription = subscriptions.findById(new SubscriptionId(id)).orElseThrow();
                subscription.cancelPending(Instant.now()); subscriptions.save(subscription); tx.setRollbackOnly();
            });
            assertEquals(SubscriptionStatus.PENDING_PAYMENT, subscriptions.findCurrent().orElseThrow().getStatus());
            var loaded = subscriptions.findById(new SubscriptionId(id)).orElseThrow();
            var foreign = Subscription.request(new SubscribedMillId(other.millId()), loaded.getContract(), Instant.now());
            var error = assertThrows(org.springframework.dao.InvalidDataAccessApiUsageException.class, () -> subscriptions.save(foreign));
            assertEquals("validation.subscription.mill.context", error.getMostSpecificCause().getMessage());
        }
        request(post("/api/v1/subscriptions"), owner.token(), "{\"planCode\":\"BASIC\"}", 409);
        assertEquals(1, jdbc.queryForObject("select count(*) from subscriptions where mill_id=?", Integer.class, owner.millId()));
    }

    @Test void concurrentRequestsCannotCreateTwoCurrentSubscriptionsForOneMill() throws Exception {
        var owner = register(); var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Integer> call = () -> { assertTrue(start.await(10, TimeUnit.SECONDS));
                return mvc.perform(auth(post("/api/v1/subscriptions"), owner.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"planCode\":\"BASIC\"}")).andReturn().getResponse().getStatus(); };
            var first = executor.submit(call); var second = executor.submit(call); start.countDown();
            var statuses = new ArrayList<>(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)));
            Collections.sort(statuses); assertEquals(List.of(201, 409), statuses);
        }
        assertEquals(1, jdbc.queryForObject("select count(*) from subscriptions where mill_id=? and current_slot=1", Integer.class, owner.millId()));
    }

    private long create(Owner owner, String plan) throws Exception {
        var response = mvc.perform(auth(post("/api/v1/subscriptions"), owner.token()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"planCode\":\"" + plan + "\"}" )).andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/v1/subscriptions/")))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }
    private Owner register() throws Exception {
        String email = UUID.randomUUID() + "@owner.test";
        String body = SecurityTestRequests.provisionOwner(context,email,PASSWORD,"Test Owner","Test Mill","Test Company");
        long millId = ((Number) JsonPath.read(body, "$.millId")).longValue();
        return new Owner(millId, email, login(email, millId));
    }
    private String login(String email, Long millId) throws Exception {
        String body = request(post("/api/v1/tokens"), null, "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD
                + "\"" + (millId == null ? "" : ",\"millId\":" + millId) + "}", 201);
        return JsonPath.read(body, "$.token");
    }
    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return token == null ? request : request.header("Authorization", "Bearer " + token);
    }
    private String request(MockHttpServletRequestBuilder request, String token, String body, int expected) throws Exception {
        return mvc.perform(auth(request, token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
    }
    private record Owner(long millId, String email, String token) {}
}
