package com.molinex.platform.commercial;

import com.jayway.jsonpath.JsonPath;
import com.molinex.platform.shared.SecurityTestRequests;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:plan-catalog;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false", "spring.jpa.open-in-view=false",
        "molinex.notifications.url=", "molinex.reporting.rebuild-on-startup=false"
})
class PlanCatalogIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    @Override protected boolean provisionPaidOperationalPlan() { return false; }
    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    private MockMvc publicMvc;
    @BeforeEach void setUp() { publicMvc = SecurityTestRequests.anonymous(context); }

    @Test void publicCatalogPublishesMonthlyMillPricesAndComparesAllFeatures() throws Exception {
        var body = publicMvc.perform(get("/api/v1/plans").header("Accept-Language", "en"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("Basic"))
                .andExpect(jsonPath("$[0].price.amount").value(99.00))
                .andExpect(jsonPath("$[1].price.amount").value(199.00))
                .andExpect(jsonPath("$[2].price.amount").value(349.00))
                .andReturn().getResponse().getContentAsString();
        for (int i = 0; i < 3; i++) {
            assertEquals("PEN", JsonPath.read(body, "$[" + i + "].price.currency"));
            assertEquals("MONTHLY", JsonPath.read(body, "$[" + i + "].price.billingPeriod"));
            assertEquals(Boolean.FALSE, JsonPath.read(body, "$[" + i + "].quotationRequired"));
            assertNull(JsonPath.read(body, "$[" + i + "].quotationMessage"));
            List<Map<String, Object>> features = JsonPath.read(body, "$[" + i + "].features");
            assertEquals(9, features.size());
            assertEquals((i + 1) * 3L, features.stream().filter(f -> Boolean.TRUE.equals(f.get("included"))).count());
        }
        publicMvc.perform(get("/api/v1/plans/basic")).andExpect(status().isOk()).andExpect(jsonPath("$.code").value("BASIC"));
        publicMvc.perform(get("/api/v1/plans/UNKNOWN")).andExpect(status().isNotFound());
    }

    @Test void spanishAndUnsupportedLanguagesResolveLabelsAtTheRestBoundary() throws Exception {
        publicMvc.perform(get("/api/v1/plans/BASIC").header("Accept-Language", "es-PE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Básico"))
                .andExpect(jsonPath("$.price.amount").value(99.00))
                .andExpect(jsonPath("$.quotationRequired").value(false))
                .andExpect(jsonPath("$.features[0].label").value("Dashboard operativo"));
        publicMvc.perform(get("/api/v1/plans/BASIC").header("Accept-Language", "fr"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Basic"));
    }

    @Test void allPublishedPlansCanCreatePendingSubscriptionsAtTheExactCatalogPrice() throws Exception {
        var mvc = SecurityTestRequests.authenticated(context);
        var codes = List.of("BASIC", "PROFESSIONAL", "ENTERPRISE");
        var amounts = List.of(99.00, 199.00, 349.00);
        for (int i = 0; i < codes.size(); i++) {
            var body = mvc.perform(post("/api/v1/subscriptions").header("Accept-Language", "es")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"planCode\":\"" + codes.get(i) + "\"}"))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.planCode").value(codes.get(i)))
                    .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                    .andExpect(jsonPath("$.price.amount").value(amounts.get(i)))
                    .andExpect(jsonPath("$.price.currency").value("PEN"))
                    .andExpect(jsonPath("$.price.billingPeriod").value("MONTHLY"))
                    .andReturn().getResponse().getContentAsString();
            long id = ((Number) JsonPath.read(body, "$.id")).longValue();
            var stored = jdbc.queryForMap("select amount,currency,billing_period from subscriptions where id=?", id);
            assertEquals(0, new java.math.BigDecimal(amounts.get(i).toString()).compareTo((java.math.BigDecimal) stored.get("amount")));
            assertEquals("PEN", stored.get("currency")); assertEquals("MONTHLY", stored.get("billing_period"));
            mvc.perform(delete("/api/v1/subscriptions/" + id)).andExpect(status().isNoContent());
        }
    }

    @Test void disabledPaymentsReturn503WithoutCreatingAnIntentOrActivatingTheSubscription() throws Exception {
        var mvc=SecurityTestRequests.authenticated(context);
        String body=mvc.perform(post("/api/v1/subscriptions").contentType(MediaType.APPLICATION_JSON).content("{\"planCode\":\"BASIC\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id=((Number)JsonPath.read(body,"$.id")).longValue();
        mvc.perform(post("/api/v1/subscriptions/"+id+"/checkout")).andExpect(status().isServiceUnavailable());
        assertEquals(0,jdbc.queryForObject("select count(*) from subscription_checkouts where subscription_id=?",Integer.class,id));
        assertEquals("PENDING_PAYMENT",jdbc.queryForObject("select status from subscriptions where id=?",String.class,id));
        mvc.perform(delete("/api/v1/subscriptions/"+id)).andExpect(status().isNoContent());
    }

    @Test void openApiCatalogIsPublicWhileSubscriptionOperationsDocumentAuthenticationAndRoles() throws Exception {
        String body = publicMvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Map<String, Map<String, Map<String, Object>>> paths = JsonPath.read(body, "$.paths");
        for (String route : List.of("/api/v1/plans", "/api/v1/plans/{code}")) {
            var operation = paths.get(route).get("get");
            assertTrue(((List<?>) operation.getOrDefault("security", List.of())).isEmpty());
            assertFalse(((Map<?, ?>) operation.get("responses")).containsKey("401"));
        }
        var operation = paths.get("/api/v1/subscriptions").get("post");
        assertFalse(((List<?>) operation.get("security")).isEmpty());
        var responses = (Map<?, ?>) operation.get("responses");
        assertTrue(responses.keySet().containsAll(Set.of("201", "400", "401", "403", "409", "422", "500")));
    }
}
