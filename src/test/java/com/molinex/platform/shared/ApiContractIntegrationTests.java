package com.molinex.platform.shared;

import com.jayway.jsonpath.JsonPath;
import com.molinex.platform.shared.interfaces.rest.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
"spring.profiles.active=audit",

        "JWT_SECRET=" + com.molinex.platform.shared.SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:api-contract;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "spring.jpa.open-in-view=false"
})
class ApiContractIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    private MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = com.molinex.platform.shared.SecurityTestRequests.authenticated(context);
    }

    @Test
    void documentsEveryOperationWithErrorsAndCorrectCreationStatus() throws Exception {
        var body = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Map<String, Map<String, Map<String, Object>>> paths = JsonPath.read(body, "$.paths");
        int operations = 0;
        for (var path : paths.entrySet()) {
            for (var method : path.getValue().entrySet()) {
                if (!java.util.Set.of("get", "post", "put", "delete").contains(method.getKey())) continue;
                operations++;
                var parameters = (java.util.List<Map<String,Object>>) method.getValue().getOrDefault("parameters",java.util.List.of());
                var language = parameters.stream().filter(parameter -> "Accept-Language".equals(parameter.get("name")) && "header".equals(parameter.get("in"))).findFirst();
                assertTrue(language.isPresent(),method.getKey()+" "+path.getKey());
                assertFalse(((Map<?,?>)language.orElseThrow().get("schema")).containsKey("enum"));
                var label = method.getKey() + " " + path.getKey();
                var responses = (Map<?, ?>) method.getValue().get("responses");
                assertTrue(responses.containsKey("400"), label);
                assertTrue(responses.containsKey("500"), label);
                boolean webhook=path.getKey().equals("/api/v1/payments/stripe/webhook");
                boolean purchaseAction=path.getKey().startsWith("/api/v1/purchases/") && (path.getKey().endsWith("/checkout") || path.getKey().endsWith("/cancel"));
                assertTrue(responses.containsKey(method.getKey().equals("post") && !webhook && !purchaseAction ? "201" : method.getKey().equals("delete") ? "204" : "200"), label);
                if (method.getKey().equals("post") && !webhook && !purchaseAction) assertFalse(responses.containsKey("200"), label);
                if (path.getKey().contains("{id}")) assertTrue(responses.containsKey("404"), label);
            }
        }
        assertEquals(73, operations);
        assertTrue(body.contains("application/problem+json"));
    }

    @Test
    void emptyBodiesAreRejectedByAllNinePostEndpoints() throws Exception {
        for (var route : new String[]{"raw-material-receptions", "production-batches", "production-records",
                "quality-results", "waste-records", "machines", "maintenance-records", "tokens", "commercial-inquiries"}) {
            mvc.perform(post("/api/v1/" + route).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
    }

    @Test
    void oversizedReceptionIsRejectedBeforeDatabaseWriteWithFieldDetails() throws Exception {
        mvc.perform(post("/api/v1/raw-material-receptions").contentType(MediaType.APPLICATION_JSON).content("""
                {"receivedAt":"2026-11-27T10:00:00Z","supplierName":"%s","originDescription":"Piura",
                 "quantityValue":1000,"quantityUnit":"KILOGRAM"}
                """.formatted("A".repeat(151))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.invalidParams[0].field").value("supplierName"));
    }

    @Test
    void malformedQueriesIdsAndJsonReturn400RatherThan500() throws Exception {
        mvc.perform(get("/api/v1/production-batches/not-a-number")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/rice-composition")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/yield-indicators").param("from", "2026-11-27T10:00:00Z")
                .param("to", "2026-11-01T10:00:00Z")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/production-records").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/production-records/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void explicitServiceUnavailableStatusIsNotReplacedByInternalServerError() {
        var response = new GlobalExceptionHandler().handleResponseStatus(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "JWT signing is unavailable"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(503, response.getBody().getStatus());
    }

    @Test
    void persistsAndReadsCoreFlowsAcrossRealContextBoundaries() throws Exception {
        long reception = create("raw-material-receptions", """
                {"receivedAt":"2026-11-27T10:00:00Z","supplierName":"Agro Norte",
                 "originDescription":"Piura","quantityValue":1000,"quantityUnit":"KILOGRAM"}
                """);
        long batch = create("production-batches", """
                {"code":"CONTRACT-FLOW-001","receptionId":%d,"registeredAt":"2026-11-27T11:00:00Z"}
                """.formatted(reception));
        String details = """
                {"batchId":%d,"processName":"Husking","processedWeightValue":900,
                 "processedWeightUnit":"KILOGRAM","startedAt":"2026-11-27T11:10:00Z",
                 "finishedAt":"2026-11-27T12:00:00Z","status":"COMPLETED","recordedAt":"2026-11-27T12:05:00Z"}
                """.formatted(batch);
        long record = create("production-records", details);
        mvc.perform(put("/api/v1/production-records/" + record).contentType(MediaType.APPLICATION_JSON)
                .content(details.replace("Husking", "Cleaning and husking")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.processName").value("Cleaning and husking"));
        long quality = create("quality-results", """
                {"productionRecordId":%d,"assessedAt":"2026-11-27T12:10:00Z","measurements":[
                 {"indicator":"WHOLE_GRAIN_PERCENTAGE","value":80,"expectedMinimum":75,"expectedMaximum":100},
                 {"indicator":"BROKEN_GRAIN_PERCENTAGE","value":20,"expectedMinimum":0,"expectedMaximum":25},
                 {"indicator":"YIELD_PERCENTAGE","value":90,"expectedMinimum":70,"expectedMaximum":100}]}
                """.formatted(record));
        long waste = create("waste-records", """
                {"productionRecordId":%d,"recordedAt":"2026-11-27T12:15:00Z","quantityValue":50,
                 "quantityUnit":"KILOGRAM","baseWeightValue":1000,"baseWeightUnit":"KILOGRAM"}
                """.formatted(record));
        long machine = create("machines", """
                {"code":"CONTRACT-MACHINE-001","name":"Husker","model":"H-200","status":"OPERATIONAL",
                 "statusChangedAt":"2026-11-27T09:00:00Z"}
                """);
        long maintenance = create("maintenance-records", """
                {"machineId":%d,"type":"PREVENTIVE","performedAt":"2026-11-27T09:30:00Z",
                 "description":"Inspection","responsiblePrincipalId":1,"responsibleDisplayName":"Ana"}
                """.formatted(machine));
        for (var entry : Map.of("raw-material-receptions", reception, "production-batches", batch,
                "production-records", record, "quality-results", quality, "waste-records", waste,
                "machines", machine, "maintenance-records", maintenance).entrySet()) {
            mvc.perform(get("/api/v1/" + entry.getKey())).andExpect(status().isOk());
            mvc.perform(get("/api/v1/" + entry.getKey() + "/" + entry.getValue()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(entry.getValue().intValue()));
            mvc.perform(get("/api/v1/" + entry.getKey() + "/2147483647")).andExpect(status().isNotFound());
        }
        mvc.perform(get("/api/v1/production-records/history")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/machines/" + machine + "/status")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/maintenance-records/by-machine/" + machine))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value((int) maintenance));
        mvc.perform(get("/api/v1/yield-indicators").param("productionRecordId", Long.toString(record)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.indicators[?(@.indicator == 'WASTE_PERCENTAGE')].value").isNotEmpty());
        mvc.perform(get("/api/v1/rice-composition").param("batchId", Long.toString(batch)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.available").value(true));
        mvc.perform(post("/api/v1/commercial-inquiries").contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Ana Perez","email":"ana@example.test","companyName":"Agro Norte",
                 "message":"Solicito informacion sobre Molinex"}
                """)).andExpect(status().isCreated());
    }

    private long create(String route, String body) throws Exception {
        var result = mvc.perform(post("/api/v1/" + route).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        if (java.util.Set.of("raw-material-receptions", "production-batches", "production-records").contains(route))
            result.andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("http://localhost/api/v1/" + route + "/")));
        var response = result.andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }
}
