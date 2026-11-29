package com.molinex.platform.shared;

import com.molinex.platform.intelligence.domain.model.events.OperationalReadingRecorded;
import com.molinex.platform.intelligence.application.commandservices.IntelligenceCommandService;
import com.molinex.platform.intelligence.domain.model.commands.RegisterOperationalReadingCommand;
import com.molinex.platform.shared.interfaces.events.PublishedMetricEvent;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest(properties={

        "JWT_SECRET=" + com.molinex.platform.shared.SecurityTestRequests.TEST_SECRET,
    "spring.profiles.active=audit",
    "spring.datasource.url=jdbc:h2:mem:completed-contexts;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa","spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop","spring.jpa.show-sql=false","spring.jpa.open-in-view=false",
    "molinex.intelligence.rules[0].variable-name=temperature",
    "molinex.intelligence.rules[0].unit-symbol=C",
    "molinex.intelligence.rules[0].minimum=0","molinex.intelligence.rules[0].maximum=80",
    "molinex.intelligence.rules[0].priority=HIGH",
    "molinex.intelligence.rules[0].recommendation=Inspect cooling and lubrication",
    "molinex.intelligence.rules[0].attention-required=true",
    "molinex.intelligence.rules[1].variable-name=pressure",
    "molinex.intelligence.rules[1].unit-symbol=bar",
    "molinex.intelligence.rules[1].minimum=0","molinex.intelligence.rules[1].maximum=5",
    "molinex.intelligence.rules[1].priority=LOW",
    "molinex.intelligence.rules[1].recommendation=Inspect pressure",
    "molinex.intelligence.rules[1].attention-required=false",
    "molinex.notifications.url=","molinex.reporting.rebuild-on-startup=false"
})
class CompletedContextsIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    @Autowired ApplicationEventPublisher events;
    @Autowired PlatformTransactionManager transactions;
    @Autowired IntelligenceCommandService commands;
    private MockMvc mvc;

    @BeforeEach void setUp() {
        mvc=com.molinex.platform.shared.SecurityTestRequests.authenticated(context);
    }
    @Test void validationMessagesFollowAcceptLanguageAndUnsupportedLanguagesFallBackToEnglish() throws Exception {
        mvc.perform(post("/api/v1/operational-readings").header("Accept-Language","es-PE")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.invalidParams[*].message",hasItem("es obligatorio")));
        mvc.perform(post("/api/v1/operational-readings").header("Accept-Language","fr")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.invalidParams[*].message",hasItem("is required")));
    }
    @Test void missingResourcesAndDomainErrorsAreLocalized() throws Exception {
        mvc.perform(get("/api/v1/operational-readings/999999").header("Accept-Language","es"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Lectura operativa no encontrada"));
        mvc.perform(get("/api/v1/reports/summary").param("start","2026-11-30").param("end","2026-11-01").header("Accept-Language","es"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("Validación fallida"));
    }
    @Test void outOfRangeReadingAutomaticallyCreatesOneAnomalyAndOneAlertAndReplayIsIdempotent() throws Exception {
        long machine=machine();
        long reading=reading(machine,"temperature","85","C");
        assertEquals(1,count("operational_anomalies","reading_id",reading));
        long anomaly=jdbc.queryForObject("select id from operational_anomalies where reading_id=?",Long.class,reading);
        assertEquals(1,count("alerts","anomaly_id",anomaly));
        publish(new OperationalReadingRecorded(reading));
        assertEquals(1,count("operational_anomalies","reading_id",reading));
        assertEquals(1,count("alerts","anomaly_id",anomaly));
        mvc.perform(get("/api/v1/maintenance-recommendations").param("machineId",Long.toString(machine)).header("Accept-Language","es"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].suggestedAction").value("Inspect cooling and lubrication"));
    }
    @Test void normalAndUnconfiguredReadingsNeverInventAnomalies() throws Exception {
        long machine=machine();
        long normal=reading(machine,"temperature","80","C");
        long unknown=reading(machine,"unknown-variable","999","units");
        assertEquals(0,count("operational_anomalies","reading_id",normal));
        assertEquals(0,count("operational_anomalies","reading_id",unknown));
    }
    @Test void anomalyThatDoesNotRequireAttentionDoesNotGenerateAnAlert() throws Exception {
        long reading=reading(machine(),"pressure","6","bar");
        long anomaly=jdbc.queryForObject("select id from operational_anomalies where reading_id=?",Long.class,reading);
        assertEquals(0,count("alerts","anomaly_id",anomaly));
    }
    @Test void missingMachineAndMismatchedUnitsAreRejectedBeforePersistence() throws Exception {
        mvc.perform(post("/api/v1/operational-readings").contentType(MediaType.APPLICATION_JSON)
                .content(readingBody(999999,"temperature","85","C"))).andExpect(status().isNotFound());
        long machine=machine();
        mvc.perform(post("/api/v1/operational-readings").contentType(MediaType.APPLICATION_JSON)
                .content(readingBody(machine,"temperature","85","F"))).andExpect(status().isBadRequest());
        assertEquals(0,count("operational_readings","machine_id",machine));
    }
    @Test void rollbackDoesNotCreateAnomaliesAlertsOrReportingRows() throws Exception {
        long machine=machine();
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            var result=commands.handle(new RegisterOperationalReadingCommand(machine,"temperature",new BigDecimal("85"),"C",Instant.parse("2026-11-27T10:00:00Z")));
            assertTrue(result.isSuccess());
            tx.setRollbackOnly();
        });
        assertEquals(0,count("operational_readings","machine_id",machine));
        assertEquals(0,jdbc.queryForObject("select count(*) from metric_projections where source_context='intelligence.readings' and dimensions_json like ?",Long.class,"%"+machine+"%"));
    }
    @Test void lifecycleRulesUpdateCurrentCountsAndRemoveResolvedRecommendations() throws Exception {
        long machine=machine();
        long reading=reading(machine,"temperature","85","C");
        long anomaly=jdbc.queryForObject("select id from operational_anomalies where reading_id=?",Long.class,reading);
        long alert=jdbc.queryForObject("select id from alerts where anomaly_id=?",Long.class,anomaly);
        mvc.perform(put("/api/v1/alerts/"+alert+"/closure")).andExpect(status().isConflict());
        mvc.perform(put("/api/v1/operational-anomalies/"+anomaly+"/resolution")).andExpect(status().isConflict());
        mvc.perform(put("/api/v1/operational-anomalies/"+anomaly+"/acknowledgement")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/operational-anomalies/"+anomaly+"/resolution")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED"));
        mvc.perform(put("/api/v1/alerts/"+alert+"/acknowledgement")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/alerts/"+alert+"/closure")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        mvc.perform(put("/api/v1/alerts/"+alert+"/acknowledgement")).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/maintenance-recommendations").param("machineId",Long.toString(machine)))
                .andExpect(status().isOk()).andExpect(jsonPath("$",hasSize(0)));
        assertEquals(0,metric("intelligence.alerts",alert,"open-alert-count").compareTo(BigDecimal.ZERO));
        assertEquals(0,metric("intelligence.anomalies",anomaly,"unresolved-anomaly-count").compareTo(BigDecimal.ZERO));
    }
    @Test void projectionsIgnoreRepeatedAndOlderEventsAndIncludeTheWholeEndDate() throws Exception {
        var measured=Instant.parse("2026-01-31T23:59:59Z");
        var published=Instant.parse("2026-02-01T01:00:00Z");
        var newer=new PublishedMetricEvent("test.snapshot",10001L,"PRODUCTION","test-weight",new BigDecimal("200"),"kg",measured,published,2,Map.of("aggregation","SUM"),fixtureMillId());
        publish(newer);publish(newer);
        publish(new PublishedMetricEvent("test.snapshot",10001L,"PRODUCTION","test-weight",new BigDecimal("100"),"kg",measured,published.minusSeconds(1),2,Map.of("aggregation","SUM"),fixtureMillId()));
        assertEquals(1,jdbc.queryForObject("select count(*) from metric_projections where source_context='test.snapshot' and source_aggregate_id=10001",Long.class));
        assertEquals(0,metric("test.snapshot",10001L,"test-weight").compareTo(new BigDecimal("200")));
        mvc.perform(get("/api/v1/reports/trends").param("start","2026-01-31").param("end","2026-01-31").param("indicator","test-weight"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.points",hasSize(1))).andExpect(jsonPath("$.points[0].value").value(200));
        mvc.perform(get("/api/v1/reports/trends").param("start","2026-02-01").param("end","2026-02-01").param("indicator","test-weight"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.points",hasSize(0)));
    }
    @Test void reportsDoNotAddValuesWithDifferentUnits() throws Exception {
        for(var unit:List.of("C","F")) publish(new PublishedMetricEvent("test.units",unit.equals("C") ? 10002L : 10003L,"OPERATIONAL","test-temperature",
                BigDecimal.TEN,unit,Instant.parse("2026-03-01T10:00:00Z"),Instant.now(),2,Map.of("aggregation","MEAN"),fixtureMillId()));
        mvc.perform(get("/api/v1/reports/trends").param("start","2026-03-01").param("end","2026-03-01").param("indicator","test-temperature"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/reports/trends").param("start","2026-03-01").param("end","2026-03-01").param("indicator","test-temperature").param("unit","C"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.points",hasSize(1))).andExpect(jsonPath("$.unit").value("C"));
    }
    @Test void productionCorrectionsReplaceTheProjectionInsteadOfAddingAnotherWeight() throws Exception {
        long reception=create("raw-material-receptions","""
                {"receivedAt":"2026-11-27T10:00:00Z","supplierName":"Agro Norte","originDescription":"Piura","quantityValue":1000,"quantityUnit":"KILOGRAM"}
                """);
        long batch=create("production-batches","""
                {"code":"%s","receptionId":%d,"registeredAt":"2026-11-27T10:00:00Z"}
                """.formatted(UUID.randomUUID(),reception));
        var body="""
                {"batchId":%d,"processName":"Husking","processedWeightValue":900,"processedWeightUnit":"KILOGRAM",
                 "startedAt":"2026-11-27T10:00:00Z","finishedAt":"2026-11-27T11:00:00Z","status":"COMPLETED","recordedAt":"2026-11-27T11:00:00Z"}
                """.formatted(batch);
        long record=create("production-records",body);
        mvc.perform(put("/api/v1/production-records/"+record).contentType(MediaType.APPLICATION_JSON).content(body.replace(":900",":850")))
                .andExpect(status().isOk());
        assertEquals(0,metric("production.records",record,"processed-weight").compareTo(new BigDecimal("850")));
        assertEquals(1,jdbc.queryForObject("select count(*) from metric_projections where source_context='production.records' and source_aggregate_id=? and metric_name='processed-weight'",Long.class,record));
        mvc.perform(get("/api/v1/reports/production").param("start","2026-11-27").param("end","2026-11-27"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rows",not(empty())));
    }
    @Test void swaggerExamplesUseTheirActualHttpStatusAndExposeTheNewRoutes() throws Exception {
        var body=mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Map<String,Object> responses=JsonPath.read(body,"$.paths['/api/v1/production-records/{id}'].get.responses");
        for(String code:List.of("400","404","500")) {
            Map<?,?> content=(Map<?,?>)((Map<?,?>)responses.get(code)).get("content");
            Map<?,?> media=(Map<?,?>)content.get("application/problem+json");
            Map<?,?> examples=(Map<?,?>)media.get("examples");
            assertNotNull(examples);
            var example=(Map<?,?>)((Map<?,?>)examples.values().iterator().next()).get("value");
            assertEquals(Integer.parseInt(code),((Number)example.get("status")).intValue());
        }
        assertTrue(body.contains("/api/v1/reports/summary"));
        assertTrue(body.contains("/api/v1/operational-readings"));
        assertFalse(body.contains("additionalProp1"));
    }

    @Test void qualityWasteAndMaintenanceEventsFeedTheirOwnReportingRows() throws Exception {
        long reception=create("raw-material-receptions","""
                {"receivedAt":"2026-11-27T10:00:00Z","supplierName":"Agro Norte","originDescription":"Piura","quantityValue":1000,"quantityUnit":"KILOGRAM"}
                """);
        long batch=create("production-batches","""
                {"code":"%s","receptionId":%d,"registeredAt":"2026-11-27T10:00:00Z"}
                """.formatted(UUID.randomUUID(),reception));
        long record=create("production-records","""
                {"batchId":%d,"processName":"Husking","processedWeightValue":900,"processedWeightUnit":"KILOGRAM",
                 "startedAt":"2026-11-27T10:00:00Z","finishedAt":"2026-11-27T11:00:00Z","status":"COMPLETED","recordedAt":"2026-11-27T11:00:00Z"}
                """.formatted(batch));
        long quality=create("quality-results","""
                {"productionRecordId":%d,"assessedAt":"2026-11-27T11:10:00Z","measurements":[
                 {"indicator":"WHOLE_GRAIN_PERCENTAGE","value":80,"expectedMinimum":75,"expectedMaximum":100},
                 {"indicator":"BROKEN_GRAIN_PERCENTAGE","value":20,"expectedMinimum":0,"expectedMaximum":25},
                 {"indicator":"YIELD_PERCENTAGE","value":90,"expectedMinimum":70,"expectedMaximum":100}]}
                """.formatted(record));
        long waste=create("waste-records","""
                {"productionRecordId":%d,"quantityValue":50,"quantityUnit":"KILOGRAM","baseWeightValue":1000,
                 "baseWeightUnit":"KILOGRAM","recordedAt":"2026-11-27T11:15:00Z"}
                """.formatted(record));
        long maintenance=create("maintenance-records","""
                {"machineId":%d,"type":"PREVENTIVE","performedAt":"2026-11-27T09:30:00Z",
                 "description":"Inspection","responsiblePrincipalId":1,"responsibleDisplayName":"Ana"}
                """.formatted(machine()));
        assertEquals(0,metric("quality.assessments",quality,"quality.yield-percentage").compareTo(new BigDecimal("90")));
        assertEquals(0,metric("quality.waste",waste,"waste-weight").compareTo(new BigDecimal("50")));
        assertEquals(0,metric("assets.maintenance",maintenance,"maintenance-count").compareTo(BigDecimal.ONE));
        mvc.perform(get("/api/v1/reports/maintenance").param("start","2026-11-27").param("end","2026-11-27"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rows",not(empty())));
    }
    @Test void rebuildingProducerSnapshotsRestoresMissingProjectionsWithoutDuplicatingExistingMetrics() throws Exception {
        long reading=reading(machine(),"temperature","50","C");
        jdbc.update("delete from metric_projections where source_context='intelligence.readings' and source_aggregate_id=?",reading);
        var bridge=context.getBean(com.molinex.platform.intelligence.application.internal.eventhandlers.IntelligenceMetricsEventHandler.class);
        org.springframework.test.util.ReflectionTestUtils.setField(bridge,"rebuild",true);
        try { bridge.rebuild(); bridge.rebuild(); }
        finally { org.springframework.test.util.ReflectionTestUtils.setField(bridge,"rebuild",false); }
        assertEquals(2,jdbc.queryForObject("select count(*) from metric_projections where source_context='intelligence.readings' and source_aggregate_id=?",Long.class,reading));
        assertEquals(0,metric("intelligence.readings",reading,"temperature").compareTo(new BigDecimal("50")));
    }
    private long machine() throws Exception {
        return create("machines","""
                {"code":"%s","name":"Husker","model":"H-200","status":"OPERATIONAL","statusChangedAt":"2026-11-27T09:00:00Z"}
                """.formatted(UUID.randomUUID()));
    }
    private String readingBody(long machine,String variable,String value,String unit) {
        return """
                {"machineId":%d,"variableName":"%s","value":%s,"unitSymbol":"%s","recordedAt":"2026-11-27T10:00:00Z"}
                """.formatted(machine,variable,value,unit);
    }
    private long reading(long machine,String variable,String value,String unit) throws Exception { return create("operational-readings",readingBody(machine,variable,value,unit)); }
    private long create(String route,String body) throws Exception {
        var result=mvc.perform(post("/api/v1/"+route).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number)JsonPath.read(result,"$.id")).longValue();
    }
    private long count(String table,String field,long id) {
        return jdbc.queryForObject("select count(*) from "+table+" where "+field+"=?",Long.class,id);
    }
    private BigDecimal metric(String context,long id,String name) {
        return jdbc.queryForObject("select metric_value from metric_projections where source_context=? and source_aggregate_id=? and metric_name=?",BigDecimal.class,context,id,name);
    }
    private void publish(Object event) { new TransactionTemplate(transactions).executeWithoutResult(tx->events.publishEvent(event)); }
}
