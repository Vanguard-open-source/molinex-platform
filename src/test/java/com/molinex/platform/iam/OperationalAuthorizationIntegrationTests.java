package com.molinex.platform.iam;

import com.jayway.jsonpath.JsonPath;
import com.molinex.platform.iam.application.internal.outboundservices.hashing.HashingService;
import com.molinex.platform.iam.application.internal.outboundservices.tokens.TokenService;
import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.interfaces.acl.AuthenticatedPrincipal;
import com.molinex.platform.shared.SecurityTestRequests;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.WebApplicationContext;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:operational-authorization;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false", "spring.jpa.open-in-view=false",
        "molinex.notifications.url="
})
class OperationalAuthorizationIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    private static final List<String> OPERATOR_COLLECTIONS = List.of("raw-material-receptions",
            "production-batches", "production-records", "quality-results", "waste-records");
    private static final List<String> TECHNICIAN_COLLECTIONS = List.of("machines", "maintenance-records",
            "operational-readings", "operational-anomalies", "alerts", "maintenance-recommendations");
    private static final List<String> MANAGEMENT_ROUTES = List.of("production-records/history", "yield-indicators",
            "reports/summary?start=2026-11-01&end=2026-11-30",
            "reports/production?start=2026-11-01&end=2026-11-30",
            "reports/maintenance?start=2026-11-01&end=2026-11-30",
            "reports/trends?indicator=temperature&start=2026-11-01&end=2026-11-30");

    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired HashingService hashing;
    @Autowired TokenService tokens;
    @Autowired JdbcTemplate jdbc;
    private MockMvc mvc;
    private User operator;
    private User technician;
    private User administrator;
    private String operatorToken;
    private String technicianToken;
    private String administratorToken;

    @BeforeEach
    void setUp() {
        mvc = SecurityTestRequests.anonymous(context);
        operator = account(Role.OPERATOR);
        technician = account(Role.TECHNICIAN);
        administrator = account(Role.ADMINISTRATOR);
        operatorToken = token(operator);
        technicianToken = token(technician);
        administratorToken = token(administrator);
    }

    @Test
    void operatorCompletesProductionAndQualityThroughTheExistingAcl() throws Exception {
        long reception = create("raw-material-receptions", receptionBody(), operatorToken);
        long batch = create("production-batches", batchBody(reception), operatorToken);
        long record = create("production-records", recordBody(batch), operatorToken);
        long quality = create("quality-results", qualityBody(record), operatorToken);
        long waste = create("waste-records", wasteBody(record), operatorToken);
        for (var entry : Map.of("raw-material-receptions", reception, "production-batches", batch,
                "production-records", record, "quality-results", quality, "waste-records", waste).entrySet()) {
            allowedGet(entry.getKey(), operatorToken);
            allowedGet(entry.getKey() + "/" + entry.getValue(), operatorToken);
        }
        allowedGet("rice-composition?batchId=" + batch, operatorToken);
        mvc.perform(authorized(put("/api/v1/production-records/" + record), operatorToken)
                        .contentType(MediaType.APPLICATION_JSON).content(recordBody(batch)))
                .andExpect(status().isOk());
    }

    @Test
    void technicianRegistersMachineryMaintenanceAndReadings() throws Exception {
        long machine = create("machines", machineBody(), technicianToken);
        long maintenance = create("maintenance-records", maintenanceBody(machine), technicianToken);
        long reading = create("operational-readings", readingBody(machine), technicianToken);
        for (var route : TECHNICIAN_COLLECTIONS) allowedGet(route, technicianToken);
        allowedGet("machines/" + machine, technicianToken);
        allowedGet("machines/" + machine + "/status", technicianToken);
        allowedGet("maintenance-records/" + maintenance, technicianToken);
        allowedGet("maintenance-records/by-machine/" + machine, technicianToken);
        allowedGet("operational-readings/" + reading, technicianToken);
    }

    @Test
    void staffCannotReadOtherOperationalAreasOrManagementReports() throws Exception {
        for (String route : TECHNICIAN_COLLECTIONS) forbidden(get("/api/v1/" + route), operatorToken);
        for (String route : OPERATOR_COLLECTIONS) forbidden(get("/api/v1/" + route), technicianToken);
        forbidden(get("/api/v1/rice-composition?batchId=1"), technicianToken);
        for (String route : MANAGEMENT_ROUTES) {
            forbidden(get("/api/v1/" + route), operatorToken);
            forbidden(get("/api/v1/" + route), technicianToken);
        }
        for (String route : List.of("machines/1", "machines/1/status", "maintenance-records/1",
                "maintenance-records/by-machine/1", "operational-readings/1", "alerts/1", "operational-anomalies/1"))
            forbidden(get("/api/v1/" + route), operatorToken);
        for (String route : OPERATOR_COLLECTIONS) forbidden(get("/api/v1/" + route + "/1"), technicianToken);
    }

    @Test
    void validUnauthorizedWritesLeaveOperationalAndReportingTablesUnchanged() throws Exception {
        var before = businessRowCounts();
        forbidden(postJson("raw-material-receptions", receptionBody()), technicianToken);
        forbidden(postJson("production-batches", batchBody(1)), technicianToken);
        forbidden(postJson("production-records", recordBody(1)), technicianToken);
        forbidden(put("/api/v1/production-records/1").contentType(MediaType.APPLICATION_JSON)
                .content(recordBody(1)), technicianToken);
        forbidden(postJson("quality-results", qualityBody(1)), technicianToken);
        forbidden(postJson("waste-records", wasteBody(1)), technicianToken);
        forbidden(postJson("machines", machineBody()), operatorToken);
        forbidden(postJson("maintenance-records", maintenanceBody(1)), operatorToken);
        forbidden(postJson("operational-readings", readingBody(1)), operatorToken);
        for (String route : List.of("alerts/1/acknowledgement", "alerts/1/closure",
                "operational-anomalies/1/acknowledgement", "operational-anomalies/1/resolution"))
            forbidden(put("/api/v1/" + route), operatorToken);
        assertEquals(before, businessRowCounts());
    }

    @Test
    void administratorHasTransversalAccessAndManagementQueries() throws Exception {
        for (String route : OPERATOR_COLLECTIONS) allowedGet(route, administratorToken);
        for (String route : TECHNICIAN_COLLECTIONS) allowedGet(route, administratorToken);
        for (String route : MANAGEMENT_ROUTES) allowedGet(route, administratorToken);
        create("raw-material-receptions", receptionBody(), administratorToken);
        create("machines", machineBody(), administratorToken);
    }

    @Test
    void reassignmentRevokesTheOldOperationalAreaWithoutReissuingTheJwt() throws Exception {
        allowedGet("production-records", operatorToken);
        forbidden(get("/api/v1/machines"), operatorToken);
        mvc.perform(authorized(put("/api/v1/users/" + operator.getId().value() + "/role"), administratorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"TECHNICIAN\"}"))
                .andExpect(status().isOk());
        forbidden(get("/api/v1/production-records"), operatorToken);
        allowedGet("machines", operatorToken);
        create("machines", machineBody(), operatorToken);
    }

    @Test
    void downgradingAnAdministratorRevokesManagementAccessForTheExistingJwt() throws Exception {
        allowedGet(MANAGEMENT_ROUTES.get(2), administratorToken);
        jdbc.update("update user_memberships set role='OPERATOR' where user_id=? and mill_id=?", administrator.getId().value(), fixtureMillId());
        forbidden(get("/api/v1/" + MANAGEMENT_ROUTES.get(2)), administratorToken);
        forbidden(get("/api/v1/users"), administratorToken);
        allowedGet("production-records", administratorToken);
    }

    @Test
    void swaggerDocumentsActual403ProblemsForAllRoleProtectedOperations() throws Exception {
        String json = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Map<String, Map<String, Map<String, Object>>> paths = JsonPath.read(json, "$.paths");
        int guarded = 0;
        for (var path : paths.entrySet()) {
            if (path.getKey().startsWith("/api/v1/purchases") || path.getKey().startsWith("/api/v1/plans") || List.of("/api/v1/tokens", "/api/v1/commercial-inquiries", "/api/v1/registrations", "/api/v1/payments/stripe/webhook", "/api/v1/mills", "/api/v1/mills/{id}", "/api/v1/users/me").contains(path.getKey()))
                continue;
            for (var operation : path.getValue().entrySet()) {
                if (!List.of("get", "post", "put", "delete").contains(operation.getKey())) continue;
                guarded++;
                var responses = (Map<?, ?>) operation.getValue().get("responses");
                assertTrue(responses.containsKey("401"), operation.getKey() + " " + path.getKey());
                assertTrue(responses.containsKey("403"), operation.getKey() + " " + path.getKey());
            }
        }
        assertEquals(58, guarded);
        assertEquals(403, ((Number) JsonPath.read(json,
                "$.paths['/api/v1/machines'].post.responses['403'].content['application/problem+json'].examples.forbidden.value.status")).intValue());
        assertEquals("AUTHORIZATION_ERROR", JsonPath.read(json,
                "$.paths['/api/v1/machines'].post.responses['403'].content['application/problem+json'].examples.forbidden.value.code"));
    }

    private void allowedGet(String route, String token) throws Exception {
        mvc.perform(authorized(get("/api/v1/" + route), token)).andExpect(status().isOk());
    }

    private void forbidden(MockHttpServletRequestBuilder request, String token) throws Exception {
        mvc.perform(authorized(request, token).header("Accept-Language", "es"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTHORIZATION_ERROR"))
                .andExpect(jsonPath("$.type").value("/api/v1/errors/authorization-error"))
                .andExpect(jsonPath("$.detail").value("No tienes permiso para realizar esta operación."));
    }

    private long create(String route, String body, String token) throws Exception {
        var response = mvc.perform(authorized(postJson(route, body), token)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private MockHttpServletRequestBuilder postJson(String route, String body) {
        return post("/api/v1/" + route).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder authorized(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

    private Map<String, Long> businessRowCounts() {
        var result = new LinkedHashMap<String, Long>();
        for (String table : List.of("raw_material_receptions", "production_batches", "production_records",
                "quality_assessments", "quality_measurements", "waste_records", "machines", "maintenance_records",
                "operational_readings", "operational_anomalies", "alerts", "metric_projections"))
            result.put(table, jdbc.queryForObject("select count(*) from " + table, Long.class));
        return result;
    }

    private User account(Role role) {
        return users.save(new User(null, new EmailAddress(UUID.randomUUID() + "@example.test"),
                new PasswordHash(hashing.encode("integration-password")), new UserProfile("Authorization test"),
                fixtureMembership(role), AccountStatus.ACTIVE));
    }

    private String token(User user) {
        return tokens.issue(new AuthenticatedPrincipal(user.getId().value(), fixtureMillId(), user.roleIn(new MillId(fixtureMillId())).orElseThrow().value()));
    }

    private String receptionBody() {
        return """
                {"receivedAt":"2026-11-27T10:00:00Z","supplierName":"Agro Norte","originDescription":"Piura",
                 "quantityValue":1000,"quantityUnit":"KILOGRAM"}
                """;
    }

    private String batchBody(long reception) {
        return """
                {"code":"%s","receptionId":%d,"registeredAt":"2026-11-27T11:00:00Z"}
                """.formatted("AUTH-" + UUID.randomUUID(), reception);
    }

    private String recordBody(long batch) {
        return """
                {"batchId":%d,"processName":"Husking","processedWeightValue":900,"processedWeightUnit":"KILOGRAM",
                 "startedAt":"2026-11-27T11:10:00Z","finishedAt":"2026-11-27T12:00:00Z","status":"COMPLETED",
                 "recordedAt":"2026-11-27T12:05:00Z"}
                """.formatted(batch);
    }

    private String qualityBody(long record) {
        return """
                {"productionRecordId":%d,"assessedAt":"2026-11-27T12:10:00Z","measurements":[
                 {"indicator":"WHOLE_GRAIN_PERCENTAGE","value":80,"expectedMinimum":75,"expectedMaximum":100},
                 {"indicator":"BROKEN_GRAIN_PERCENTAGE","value":20,"expectedMinimum":0,"expectedMaximum":25},
                 {"indicator":"YIELD_PERCENTAGE","value":90,"expectedMinimum":70,"expectedMaximum":100}]}
                """.formatted(record);
    }

    private String wasteBody(long record) {
        return """
                {"productionRecordId":%d,"recordedAt":"2026-11-27T12:15:00Z","quantityValue":50,
                 "quantityUnit":"KILOGRAM","baseWeightValue":1000,"baseWeightUnit":"KILOGRAM"}
                """.formatted(record);
    }

    private String machineBody() {
        return """
                {"code":"%s","name":"Husker","model":"H-200","status":"OPERATIONAL",
                 "statusChangedAt":"2026-11-27T09:00:00Z"}
                """.formatted("AUTH-" + UUID.randomUUID());
    }

    private String maintenanceBody(long machine) {
        return """
                {"machineId":%d,"type":"PREVENTIVE","performedAt":"2026-11-27T09:30:00Z",
                 "description":"Inspection","responsiblePrincipalId":%d,"responsibleDisplayName":"Technician"}
                """.formatted(machine, technician.getId().value());
    }

    private String readingBody(long machine) {
        return """
                {"machineId":%d,"variableName":"temperature","value":85.5,"unitSymbol":"C",
                 "recordedAt":"2026-11-27T10:00:00Z"}
                """.formatted(machine);
    }
}
