package com.molinex.platform.commercial;
import com.jayway.jsonpath.JsonPath;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.*;
import com.molinex.platform.shared.SecurityTestRequests;
import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.profiles.active=audit","JWT_SECRET="+SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:subscription-access;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false","spring.jpa.open-in-view=false","molinex.notifications.url=","molinex.reporting.rebuild-on-startup=false"})
class SubscriptionAccessIntegrationTests {
    private static final String PASSWORD="EntitlementTest123!";
    private static final String SUMMARY="reports/summary?start=2026-11-01&end=2026-11-30";
    private static final String REPORT="reports/production?start=2026-11-01&end=2026-11-30";
    private static final String MAINTENANCE_REPORT="reports/maintenance?start=2026-11-01&end=2026-11-30";
    private static final String TRENDS="reports/trends?indicator=temperature&start=2026-11-01&end=2026-11-30";
    @Autowired WebApplicationContext context;
    @Autowired SubscriptionRepository subscriptions;
    @Autowired SubscriptionPlanRepository plans;
    @Autowired TransactionTemplate transactions;
    @Autowired JdbcTemplate jdbc;
    private MockMvc mvc;
    @BeforeEach void setup(){mvc=SecurityTestRequests.anonymous(context);}

    @Test void noSubscriptionOrPendingPaymentCannotUseOperationsButCanPurchaseAndManageAccounts() throws Exception {
        var owner=register();
        mvc.perform(auth(get("/api/v1/subscription-access"),owner.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false)).andExpect(jsonPath("$.features[?(@.included == true)]").isEmpty());
        for(String route:List.of("production-records","quality-results","machines",SUMMARY))check(owner,route,403);
        mvc.perform(get("/api/v1/plans")).andExpect(status().isOk());
        request(post("/api/v1/subscriptions"),owner.token(),"{\"planCode\":\"BASIC\"}",201);
        check(owner,"subscriptions/current",200);check(owner,"users",200);
        check(owner,"production-records",403);
        mvc.perform(get("/api/v1/production-records")).andExpect(status().isUnauthorized());
    }
    @Test void basicAllowsProductionQualityAndDashboardButDeniesPremiumFunctions() throws Exception {
        var owner=register();paid(owner,PlanCode.BASIC,SubscriptionStatus.ACTIVE,false);
        for(String route:List.of("raw-material-receptions","production-batches","production-records","quality-results","waste-records",SUMMARY))check(owner,route,200);
        for(String route:List.of("production-records/history","machines","maintenance-records","alerts",REPORT,MAINTENANCE_REPORT,TRENDS))check(owner,route,403);
    }
    @Test void professionalAddsTraceabilityMaintenanceAndAlertsButNotAdvancedReports() throws Exception {
        var owner=register();paid(owner,PlanCode.PROFESSIONAL,SubscriptionStatus.ACTIVE,false);
        for(String route:List.of("production-records/history","machines","maintenance-records","operational-readings","operational-anomalies","alerts","maintenance-recommendations",SUMMARY))check(owner,route,200);
        for(String route:List.of(REPORT,MAINTENANCE_REPORT,TRENDS))check(owner,route,403);
    }
    @Test void enterpriseCanUseEveryImplementedPlanCapability() throws Exception {
        var owner=register();paid(owner,PlanCode.ENTERPRISE,SubscriptionStatus.ACTIVE,false);
        for(String route:List.of("production-records/history","machines","alerts",SUMMARY,REPORT,MAINTENANCE_REPORT,TRENDS))check(owner,route,200);
    }
    @Test void paidAccessEndsAtThePeriodBoundaryEvenWithoutANotification() throws Exception {
        var owner=register();paid(owner,PlanCode.ENTERPRISE,SubscriptionStatus.ACTIVE,true);
        for(String route:List.of("production-records","machines",SUMMARY,REPORT))check(owner,route,403);
        check(owner,"subscriptions/current",200);
    }
    @Test void pastDueAndTerminalSubscriptionsDoNotGrantBenefits() throws Exception {
        for(var status:List.of(SubscriptionStatus.PAST_DUE,SubscriptionStatus.CANCELED,SubscriptionStatus.EXPIRED)) {
            var owner=register();paid(owner,PlanCode.ENTERPRISE,status,false);
            check(owner,"production-records",403);check(owner,REPORT,403);
        }
    }
    @Test void anotherMillsSubscriptionOrClientClaimsNeverGrantAccessAndDeniedWritesDoNotPersist() throws Exception {
        var paid=register();var unpaid=register();paid(paid,PlanCode.ENTERPRISE,SubscriptionStatus.ACTIVE,false);
        mvc.perform(auth(get("/api/v1/machines"),unpaid.token()).header("X-Mill-Id",paid.mill()).header("X-Plan","ENTERPRISE"))
                .andExpect(status().isForbidden());
        String body="{\"code\":\"DENIED\",\"name\":\"Husker\",\"model\":\"H1\",\"status\":\"OPERATIONAL\",\"statusChangedAt\":\"2026-11-27T09:00:00Z\"}";
        request(post("/api/v1/machines"),unpaid.token(),body,403);
        assertEquals(0,jdbc.queryForObject("select count(*) from machines where mill_id=?",Integer.class,unpaid.mill()));
        check(paid,"machines",200);
    }
    @Test void premiumPlanNeverOverridesTheStaffRoleAndDenialsAreLocalized() throws Exception {
        var owner=register();paid(owner,PlanCode.ENTERPRISE,SubscriptionStatus.ACTIVE,false);
        String email=UUID.randomUUID()+"@staff.test";
        request(post("/api/v1/users"),owner.token(),"{\"email\":\""+email+"\",\"password\":\""+PASSWORD+"\",\"fullName\":\"Operator\",\"role\":\"OPERATOR\"}",201);
        String staff=login(email,owner.mill());
        mvc.perform(auth(get("/api/v1/production-records"),staff)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/v1/machines"),staff).header("Accept-Language","es"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("AUTHORIZATION_ERROR"))
                .andExpect(jsonPath("$.detail").value("No tienes permiso para realizar esta operación."));
        var basic=register();paid(basic,PlanCode.BASIC,SubscriptionStatus.ACTIVE,false);
        mvc.perform(auth(get("/api/v1/machines"),basic.token()).header("Accept-Language","es"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("AUTHORIZATION_ERROR"));
    }
    @Test void staffCanReadPlanFlagsWithoutBillingDetailsAndMustStillRespectItsRole() throws Exception {
        var owner=register();paid(owner,PlanCode.ENTERPRISE,SubscriptionStatus.ACTIVE,false);
        String email=UUID.randomUUID()+"@staff.test";
        request(post("/api/v1/users"),owner.token(),"{\"email\":\""+email+"\",\"password\":\""+PASSWORD+"\",\"fullName\":\"Operator\",\"role\":\"OPERATOR\"}",201);
        String staff=login(email,owner.mill());
        mvc.perform(auth(get("/api/v1/subscription-access"),staff).header("Accept-Language","es"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.features.length()").value(9)).andExpect(jsonPath("$.features[?(@.included == false)]").isEmpty())
                .andExpect(jsonPath("$.price").doesNotExist()).andExpect(jsonPath("$.externalReference").doesNotExist());
        mvc.perform(auth(get("/api/v1/subscriptions/current"),staff)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/v1/"+REPORT),staff)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/subscription-access")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/subscription-access'].get.responses['500']").exists());
    }

    private void paid(Owner owner,PlanCode code,SubscriptionStatus target,boolean expiredPeriod) {
        try(var scope=MillContext.open(owner.mill())) {
            transactions.executeWithoutResult(tx->{
                var plan=plans.findByCode(code).orElseThrow();var now=Instant.now();
                var start=now.minusSeconds(7200);var end=expiredPeriod?now.minusSeconds(3600):now.plusSeconds(3600);
                var subscription=subscriptions.save(Subscription.request(new SubscribedMillId(owner.mill()),
                        new PlanContract(code,plan.price().orElseThrow(),plan.features()),start.minusSeconds(60)));
                subscription.activate(new ExternalSubscriptionReference("sub_fixture_"+subscription.getId().value()),new SubscriptionPeriod(start,end),start.plusSeconds(1));
                if(target==SubscriptionStatus.PAST_DUE)subscription.markPastDue(now.minusSeconds(1));
                else if(target==SubscriptionStatus.CANCELED||target==SubscriptionStatus.EXPIRED)subscription.endConfirmed(target,now.minusSeconds(1));
                subscriptions.save(subscription);
            });
        }
    }
    private Owner register() throws Exception {
        String email=UUID.randomUUID()+"@owner.test";
        String json= SecurityTestRequests.provisionOwner(context,email,PASSWORD,"Test Owner","Test Mill","Test Company");
        long mill=((Number)JsonPath.read(json,"$.millId")).longValue();return new Owner(mill,login(email,mill));
    }
    private String login(String email,long mill)throws Exception{return JsonPath.read(request(post("/api/v1/tokens"),null,"{\"email\":\""+email+"\",\"password\":\""+PASSWORD+"\",\"millId\":"+mill+"}",201),"$.token");}
    private void check(Owner owner,String route,int status)throws Exception{mvc.perform(auth(get("/api/v1/"+route),owner.token())).andExpect(status().is(status));}
    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request,String token){return token==null?request:request.header("Authorization","Bearer "+token);}
    private String request(MockHttpServletRequestBuilder request,String token,String json,int status)throws Exception{return mvc.perform(auth(request,token).contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().is(status)).andReturn().getResponse().getContentAsString();}
    private record Owner(long mill,String token){}
}
