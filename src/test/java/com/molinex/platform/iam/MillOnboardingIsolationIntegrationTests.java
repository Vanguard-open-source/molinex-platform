package com.molinex.platform.iam;

import com.jayway.jsonpath.JsonPath;
import com.molinex.platform.shared.SecurityTestRequests;
import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import com.molinex.platform.production.application.internal.eventhandlers.ProductionMetricsEventHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.WebApplicationContext;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:mill-onboarding-isolation;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false", "spring.jpa.open-in-view=false",
        "molinex.notifications.url=", "molinex.reporting.rebuild-on-startup=false",
        "molinex.intelligence.rules[0].variable-name=temperature",
        "molinex.intelligence.rules[0].unit-symbol=C",
        "molinex.intelligence.rules[0].minimum=0", "molinex.intelligence.rules[0].maximum=80",
        "molinex.intelligence.rules[0].priority=HIGH",
        "molinex.intelligence.rules[0].recommendation=Inspect cooling and lubrication",
        "molinex.intelligence.rules[0].attention-required=true"
})
class MillOnboardingIsolationIntegrationTests {
    private static final String PASSWORD = "OwnerOnly123!";
    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    @Autowired ProductionMetricsEventHandler productionMetrics;
    private MockMvc mvc;

    @BeforeEach void setUp() { mvc = SecurityTestRequests.anonymous(context); }

    @Test void onboardingCreatesTheInitialAdministratorAndStaffMembershipsWithoutManualSeeding() throws Exception {
        var owner = register();
        mvc.perform(auth(get("/api/v1/mills"), owner.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(owner.millId())).andExpect(jsonPath("$[0].role").value("ADMINISTRATOR"));
        mvc.perform(auth(get("/api/v1/users/me"), owner.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.millId").value(owner.millId())).andExpect(jsonPath("$.role").value("ADMINISTRATOR"));
        String hash = jdbc.queryForObject("select credential from users where id=?", String.class, owner.userId());
        assertNotNull(hash);
        assertNotEquals(PASSWORD, hash);
        assertTrue(hash.startsWith("$2"));
        String email = UUID.randomUUID() + "@staff.test";
        var staff = request(post("/api/v1/users"), owner.token(), staffBody(email, "OPERATOR"), 201);
        long staffId = number(staff, "$.id");
        assertEquals(owner.millId(), jdbc.queryForObject("select mill_id from user_memberships where user_id=?", Long.class, staffId));
        String token = login(email, null);
        mvc.perform(auth(get("/api/v1/production-records"), token)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/machines"), token)).andExpect(status().isForbidden());
        assertTrue(MillContext.current().isEmpty());
    }

    @Test void duplicateInvalidAndFailedRegistrationsLeaveNoPartialCustomerOrMill() throws Exception {
        var owner = register();
        var before = onboardingCounts();
        assertTrue(context.getBean(com.molinex.platform.iam.application.commandservices.MillCommandService.class).handle(new com.molinex.platform.iam.domain.model.commands.RegisterMillOwnerCommand(owner.email(),PASSWORD,"Owner","Another mill","Company")).isFailure());
        request(post("/api/v1/registrations"), null, registrationBody(UUID.randomUUID() + "@test.test", ""), 400);
        assertEquals(before, onboardingCounts());
        String email = UUID.randomUUID() + "@rollback.test";
        jdbc.execute("alter table mills add constraint test_reject_mill check(name <> 'Rollback fixture')");
        try {
            assertTrue(context.getBean(com.molinex.platform.iam.application.commandservices.MillCommandService.class).handle(new com.molinex.platform.iam.domain.model.commands.RegisterMillOwnerCommand(email,PASSWORD,"Owner","Rollback fixture","Company")).isFailure());
            assertEquals(before, onboardingCounts());
            assertEquals(0, jdbc.queryForObject("select count(*) from users where email=?", Integer.class, email));
        } finally { jdbc.execute("alter table mills drop constraint test_reject_mill"); }
    }

    @Test void foreignIdentifiersCannotReadMutateOrLinkOperationalDataAcrossMills() throws Exception {
        var first = register();
        var second = register();
        String code = "SAME-" + UUID.randomUUID();
        var a = flow(first, code, 900);
        var b = flow(second, code, 100);
        long quality = create("quality-results", qualityBody(a.record()), first.token());
        long waste = create("waste-records", wasteBody(a.record()), first.token());
        long maintenance = create("maintenance-records", maintenanceBody(a.machine(), first.userId()), first.token());
        long reading = create("operational-readings", readingBody(a.machine()), first.token());
        var ids = Map.of("raw-material-receptions", a.reception(), "production-batches", a.batch(),
                "production-records", a.record(), "quality-results", quality, "waste-records", waste,
                "machines", a.machine(), "maintenance-records", maintenance, "operational-readings", reading);
        for (var entry : ids.entrySet())
            mvc.perform(auth(get("/api/v1/" + entry.getKey() + "/" + entry.getValue()), second.token())).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/v1/machines/" + a.machine() + "/status"), second.token())).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/v1/rice-composition?batchId=" + a.batch()), second.token())).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/v1/mills/" + first.millId()), second.token())).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/v1/users/" + first.userId()), second.token())).andExpect(status().isNotFound());
        request(put("/api/v1/users/" + first.userId() + "/role"), second.token(), "{\"role\":\"OPERATOR\"}", 404);
        var before = operationalCounts();
        request(post("/api/v1/production-batches"), second.token(), batchBody(a.reception(), "FOREIGN-" + UUID.randomUUID()), 404);
        request(post("/api/v1/production-records"), second.token(), recordBody(a.batch(), 100), 404);
        request(put("/api/v1/production-records/" + a.record()), second.token(), recordBody(a.batch(), 100), 404);
        request(post("/api/v1/quality-results"), second.token(), qualityBody(a.record()), 404);
        request(post("/api/v1/waste-records"), second.token(), wasteBody(a.record()), 404);
        request(post("/api/v1/maintenance-records"), second.token(), maintenanceBody(a.machine(), second.userId()), 404);
        request(post("/api/v1/operational-readings"), second.token(), readingBody(a.machine()), 404);
        assertEquals(before, operationalCounts());
        for (var entry : Map.of("raw-material-receptions", b.reception(), "production-batches", b.batch(),
                "production-records", b.record(), "machines", b.machine()).entrySet())
            mvc.perform(auth(get("/api/v1/" + entry.getKey()), second.token())).andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(entry.getValue()));
        mvc.perform(auth(get("/api/v1/production-records/" + a.record()), first.token())
                        .header("X-Mill-Id", second.millId())).andExpect(status().isOk());
        assertTrue(MillContext.current().isEmpty());
    }

    @Test void oneAccountCanHaveDifferentRolesAndRevocationIsLimitedToTheSelectedMill() throws Exception {
        var a = register();
        var b = register();
        request(post("/api/v1/memberships"), b.token(), membershipBody(a.email(), "OPERATOR"), 201);
        String selectedB = login(a.email(), b.millId());
        mvc.perform(auth(get("/api/v1/production-records"), selectedB)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/machines"), selectedB)).andExpect(status().isForbidden());
        request(put("/api/v1/users/" + a.userId() + "/role"), b.token(), "{\"role\":\"TECHNICIAN\"}", 200);
        mvc.perform(auth(get("/api/v1/production-records"), selectedB)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/v1/machines"), selectedB)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/reports/summary?start=2026-11-01&end=2026-11-30"), a.token())).andExpect(status().isOk());
        mvc.perform(auth(delete("/api/v1/memberships/" + a.userId()), b.token())).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/v1/machines"), selectedB)).andExpect(status().isUnauthorized());
        mvc.perform(auth(get("/api/v1/machines"), a.token())).andExpect(status().isOk());
        assertEquals(1, jdbc.queryForObject("select count(*) from user_memberships where user_id=?", Integer.class, a.userId()));
    }

    @Test void anAccountWithSeveralMillsMustSelectOneBeforeOperationalAccess() throws Exception {
        var owner = register();
        String created = request(post("/api/v1/mills"), owner.token(), "{\"name\":\"Second mill\",\"companyName\":\"Agro Sur\"}", 201);
        long second = number(created, "$.id");
        String response = loginResponse(owner.email(), null);
        String identity = JsonPath.read(response, "$.token");
        assertNull(JsonPath.read(response, "$.millId"));
        assertNull(JsonPath.read(response, "$.role"));
        mvc.perform(auth(get("/api/v1/mills"), identity)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(auth(get("/api/v1/users/me"), identity)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/production-records"), identity)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/v1/users"), identity)).andExpect(status().isForbidden());
        String selected = login(owner.email(), second);
        mvc.perform(auth(get("/api/v1/production-records"), selected)).andExpect(status().isForbidden());
        com.molinex.platform.shared.PaidSubscriptionFixtures.enterprise(context,second);
        mvc.perform(auth(get("/api/v1/production-records"), selected)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post("/api/v1/mills").contentType(MediaType.APPLICATION_JSON).content("{}" )).andExpect(status().isUnauthorized());
    }

    @Test void reportsAndSnapshotReconstructionPreserveMillOwnership() throws Exception {
        var a = register();
        var b = register();
        var first = flow(a, "R-" + UUID.randomUUID(), 900);
        var second = flow(b, "R-" + UUID.randomUUID(), 100);
        reportWeight(a.token(), 900);
        reportWeight(b.token(), 100);
        jdbc.update("delete from metric_projections where mill_id=? and source_context='production.records' and source_aggregate_id=?", a.millId(), first.record());
        ReflectionTestUtils.setField(productionMetrics, "rebuild", true);
        try { productionMetrics.rebuild(); productionMetrics.rebuild(); }
        finally { ReflectionTestUtils.setField(productionMetrics, "rebuild", false); }
        reportWeight(a.token(), 900);
        reportWeight(b.token(), 100);
        assertEquals(2, jdbc.queryForObject("select count(*) from metric_projections where mill_id=? and source_context='production.records' and source_aggregate_id=?", Integer.class, a.millId(), first.record()));
        assertEquals(2, jdbc.queryForObject("select count(*) from metric_projections where mill_id=? and source_context='production.records' and source_aggregate_id=?", Integer.class, b.millId(), second.record()));
        assertTrue(MillContext.current().isEmpty());
    }

    @Test void staffCannotGrantMembershipsAndTheInitialOwnerCannotLoseAdministratorAccess() throws Exception {
        var owner = register();
        var other = register();
        String email = UUID.randomUUID() + "@staff.test";
        request(post("/api/v1/users"), owner.token(), staffBody(email, "OPERATOR"), 201);
        String operator = login(email, null);
        var before = onboardingCounts();
        request(post("/api/v1/memberships"), operator, membershipBody(other.email(), "ADMINISTRATOR"), 403);
        mvc.perform(auth(delete("/api/v1/memberships/" + owner.userId()), operator)).andExpect(status().isForbidden());
        request(put("/api/v1/users/" + owner.userId() + "/role"), owner.token(), "{\"role\":\"OPERATOR\"}", 400);
        mvc.perform(auth(delete("/api/v1/memberships/" + owner.userId()), owner.token())).andExpect(status().isBadRequest());
        assertEquals(before, onboardingCounts());
    }

    @Test void unauthorizedMillSelectionAndInactiveMillsCannotBeUsedWithAnExistingToken() throws Exception {
        var a = register();
        var b = register();
        request(post("/api/v1/tokens"), null, loginBody(a.email(), b.millId()), 401);
        jdbc.update("update mills set status='INACTIVE' where id=?", a.millId());
        mvc.perform(auth(get("/api/v1/production-records"), a.token())).andExpect(status().isUnauthorized());
        request(post("/api/v1/tokens"), null, loginBody(a.email(), a.millId()), 401);
        mvc.perform(get("/api/v1/production-records")).andExpect(status().isUnauthorized());
        assertTrue(MillContext.current().isEmpty());
    }

    @Test void selectedMillCannotBeOverriddenThroughRequestBodiesOrHeaders() throws Exception {
        var a = register();
        var b = register();
        String body = receptionBody().replace("}", ",\"millId\":" + b.millId() + "}");
        String response = request(post("/api/v1/raw-material-receptions").header("X-Mill-Id", b.millId()), a.token(), body, 201);
        long id = number(response, "$.id");
        assertEquals(a.millId(), jdbc.queryForObject("select mill_id from raw_material_receptions where id=?", Long.class, id));
        mvc.perform(auth(get("/api/v1/raw-material-receptions/" + id), b.token())).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/v1/raw-material-receptions"), a.token())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(auth(get("/api/v1/raw-material-receptions"), b.token())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        assertTrue(MillContext.current().isEmpty());
    }

    @Test void generatedAnomaliesAndAlertsCannotBeViewedOrAttendedFromAnotherMill() throws Exception {
        var a = register();
        var b = register();
        var source = flow(a, "ALERT-" + UUID.randomUUID(), 100);
        long reading = create("operational-readings", readingBody(source.machine()).replace("\"value\":50", "\"value\":85"), a.token());
        long anomaly = jdbc.queryForObject("select id from operational_anomalies where mill_id=? and reading_id=?", Long.class, a.millId(), reading);
        long alert = jdbc.queryForObject("select id from alerts where mill_id=? and anomaly_id=?", Long.class, a.millId(), anomaly);
        String anomalyStatus = jdbc.queryForObject("select status from operational_anomalies where id=?", String.class, anomaly);
        String alertStatus = jdbc.queryForObject("select status from alerts where id=?", String.class, alert);
        mvc.perform(auth(get("/api/v1/operational-anomalies/" + anomaly), a.token())).andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/alerts/" + alert), a.token())).andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/operational-anomalies/" + anomaly), b.token())).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/v1/alerts/" + alert), b.token())).andExpect(status().isNotFound());
        for (var route : List.of("operational-anomalies/" + anomaly + "/acknowledgement",
                "operational-anomalies/" + anomaly + "/resolution", "alerts/" + alert + "/acknowledgement", "alerts/" + alert + "/closure"))
            mvc.perform(auth(put("/api/v1/" + route), b.token())).andExpect(status().isNotFound());
        assertEquals(anomalyStatus, jdbc.queryForObject("select status from operational_anomalies where id=?", String.class, anomaly));
        assertEquals(alertStatus, jdbc.queryForObject("select status from alerts where id=?", String.class, alert));
        mvc.perform(auth(get("/api/v1/alerts"), b.token())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        for (var route : List.of("operational-anomalies/" + anomaly + "/acknowledgement",
                "operational-anomalies/" + anomaly + "/resolution", "alerts/" + alert + "/acknowledgement", "alerts/" + alert + "/closure"))
            mvc.perform(auth(put("/api/v1/" + route), a.token())).andExpect(status().isOk());
        assertEquals(0, jdbc.queryForObject("select count(*) from metric_projections where mill_id=? and source_context like 'intelligence.%'", Integer.class, b.millId()));
        assertTrue(MillContext.current().isEmpty());
    }

    private Owner register() throws Exception {
        String email = UUID.randomUUID() + "@owner.test";
        String json = SecurityTestRequests.provisionOwner(context,email,PASSWORD,"Test Owner","Molino Norte","Test Company");
        long id = number(json, "$.millId");
        com.molinex.platform.shared.PaidSubscriptionFixtures.enterprise(context,id);
        return new Owner(number(json, "$.userId"), id, email, login(email, id));
    }
    private String login(String email, Long millId) throws Exception { return JsonPath.read(loginResponse(email, millId), "$.token"); }
    private String loginResponse(String email, Long millId) throws Exception { return request(post("/api/v1/tokens"), null, loginBody(email, millId), 201); }
    private Flow flow(Owner owner, String code, int weight) throws Exception {
        long reception = create("raw-material-receptions", receptionBody(), owner.token());
        long batch = create("production-batches", batchBody(reception, code), owner.token());
        long record = create("production-records", recordBody(batch, weight), owner.token());
        long machine = create("machines", "{\"code\":\"" + code + "\",\"name\":\"Husker\",\"model\":\"H-200\",\"status\":\"OPERATIONAL\",\"statusChangedAt\":\"2026-11-27T09:00:00Z\"}", owner.token());
        return new Flow(reception, batch, record, machine);
    }
    private long create(String route, String body, String token) throws Exception { return number(request(post("/api/v1/" + route), token, body, 201), "$.id"); }
    private long number(String json, String path) { return ((Number) JsonPath.read(json, path)).longValue(); }
    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) { return token == null ? request : request.header("Authorization", "Bearer " + token); }
    private String request(MockHttpServletRequestBuilder request, String token, String body, int expected) throws Exception {
        var result = mvc.perform(auth(request, token).contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
        assertEquals(expected, result.getResponse().getStatus(), result.getRequest().getRequestURI() + ": " + result.getResponse().getContentAsString());
        return result.getResponse().getContentAsString();
    }
    private void reportWeight(String token, int expected) throws Exception {
        String response = mvc.perform(auth(get("/api/v1/reports/summary?start=2026-11-27&end=2026-11-27"), token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Number> values = JsonPath.read(response, "$.metrics[?(@.name=='processed-weight')].value");
        assertEquals(1, values.size());
        assertEquals(0, new BigDecimal(values.getFirst().toString()).compareTo(BigDecimal.valueOf(expected)));
    }
    private Map<String, Long> onboardingCounts() { return counts(List.of("users", "mills", "user_memberships")); }
    private Map<String, Long> operationalCounts() { return counts(List.of("raw_material_receptions", "production_batches", "production_records", "quality_assessments", "waste_records", "machines", "maintenance_records", "operational_readings", "metric_projections")); }
    private Map<String, Long> counts(List<String> tables) {
        var counts = new LinkedHashMap<String, Long>();
        for (var table : tables) counts.put(table, jdbc.queryForObject("select count(*) from " + table, Long.class));
        return counts;
    }
    private String registrationBody(String email, String name) { return "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"fullName\":\"Ana Perez\",\"millName\":\"" + name + "\",\"companyName\":\"Agro Norte\"}"; }
    private String loginBody(String email, Long mill) { return "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"" + (mill == null ? "" : ",\"millId\":" + mill) + "}"; }
    private String staffBody(String email, String role) { return "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"fullName\":\"Staff member\",\"role\":\"" + role + "\"}"; }
    private String membershipBody(String email, String role) { return "{\"email\":\"" + email + "\",\"role\":\"" + role + "\"}"; }
    private String receptionBody() { return "{\"receivedAt\":\"2026-11-27T10:00:00Z\",\"supplierName\":\"Agro Norte\",\"originDescription\":\"Piura\",\"quantityValue\":1000,\"quantityUnit\":\"KILOGRAM\"}"; }
    private String batchBody(long reception, String code) { return "{\"code\":\"" + code + "\",\"receptionId\":" + reception + ",\"registeredAt\":\"2026-11-27T11:00:00Z\"}"; }
    private String recordBody(long batch, int weight) { return "{\"batchId\":" + batch + ",\"processName\":\"Husking\",\"processedWeightValue\":" + weight + ",\"processedWeightUnit\":\"KILOGRAM\",\"startedAt\":\"2026-11-27T11:10:00Z\",\"finishedAt\":\"2026-11-27T12:00:00Z\",\"status\":\"COMPLETED\",\"recordedAt\":\"2026-11-27T12:05:00Z\"}"; }
    private String qualityBody(long record) { return "{\"productionRecordId\":" + record + ",\"assessedAt\":\"2026-11-27T12:10:00Z\",\"measurements\":[{\"indicator\":\"WHOLE_GRAIN_PERCENTAGE\",\"value\":80,\"expectedMinimum\":75,\"expectedMaximum\":100},{\"indicator\":\"BROKEN_GRAIN_PERCENTAGE\",\"value\":20,\"expectedMinimum\":0,\"expectedMaximum\":25},{\"indicator\":\"YIELD_PERCENTAGE\",\"value\":90,\"expectedMinimum\":70,\"expectedMaximum\":100}]}"; }
    private String wasteBody(long record) { return "{\"productionRecordId\":" + record + ",\"recordedAt\":\"2026-11-27T12:15:00Z\",\"quantityValue\":50,\"quantityUnit\":\"KILOGRAM\",\"baseWeightValue\":1000,\"baseWeightUnit\":\"KILOGRAM\"}"; }
    private String maintenanceBody(long machine, long owner) { return "{\"machineId\":" + machine + ",\"type\":\"PREVENTIVE\",\"performedAt\":\"2026-11-27T09:30:00Z\",\"description\":\"Inspection\",\"responsiblePrincipalId\":" + owner + ",\"responsibleDisplayName\":\"Ana\"}"; }
    private String readingBody(long machine) { return "{\"machineId\":" + machine + ",\"variableName\":\"temperature\",\"value\":50,\"unitSymbol\":\"C\",\"recordedAt\":\"2026-11-27T10:00:00Z\"}"; }
    private record Owner(long userId, long millId, String email, String token) {}
    private record Flow(long reception, long batch, long record, long machine) {}
}
