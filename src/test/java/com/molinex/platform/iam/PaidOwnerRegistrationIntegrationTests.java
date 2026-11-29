package com.molinex.platform.iam;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.shared.SecurityTestRequests;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.http.MediaType;
import java.time.Instant;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"spring.profiles.active=audit","JWT_SECRET="+SecurityTestRequests.TEST_SECRET,
 "spring.datasource.url=jdbc:h2:mem:paid-owner-registration;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=",
 "spring.jpa.hibernate.ddl-auto=create-drop","spring.jpa.show-sql=false","spring.jpa.open-in-view=false","molinex.reporting.rebuild-on-startup=false",
 "molinex.payments.stripe.enabled=true","molinex.payments.stripe.secret-key=sk_test_fixture","molinex.payments.stripe.webhook-secret=whsec_fixture",
 "molinex.payments.stripe.success-url=http://localhost:4200/commercial/purchase","molinex.payments.stripe.cancel-url=http://localhost:4200/commercial/purchase"})
class PaidOwnerRegistrationIntegrationTests {
 @Autowired WebApplicationContext context;
 @Autowired JdbcTemplate jdbc;
 @MockitoBean SubscriptionPaymentGateway gateway;
 MockMvc mvc;
 static final String KEY="a".repeat(43),PASSWORD="DemoRegistration123!";
 @BeforeEach void setup(){
  mvc=SecurityTestRequests.anonymous(context);
  doAnswer(c->session(c.getArgument(0),"open")).when(gateway).createVisitor(any(),any(),any());
  doAnswer(c->session(c.getArgument(0),"complete")).when(gateway).retrieve(any(),any());
  doAnswer(c->new PaymentSnapshot("sub_"+((PaymentCheckout)c.getArgument(0)).key().toString().replace("-",""),PaymentSnapshot.State.PAID,
   new SubscriptionPeriod(Instant.now().minusSeconds(60),Instant.now().plusSeconds(2592000)))).when(gateway).snapshot(any(),any(),any());
 }
 HostedCheckout session(PaymentCheckout p,String state){return new HostedCheckout("cs_test_"+p.key().toString().replace("-",""),"https://checkout.stripe.com/c/pay/test",Instant.now().plusSeconds(3600),state,"sub_"+p.key().toString().replace("-",""));}
 record Purchase(UUID id,String email){}
 Purchase start() throws Exception {
  var p=new Purchase(UUID.randomUUID(),UUID.randomUUID()+"@buyer.test");start(p,201);return p;
 }
 void start(Purchase p,int expected) throws Exception {
  mvc.perform(post("/api/v1/purchases").header("X-Purchase-Token",KEY).contentType(MediaType.APPLICATION_JSON)
   .content("{\"id\":\""+p.id()+"\",\"email\":\""+p.email()+"\",\"planCode\":\"BASIC\"}"))
   .andExpect(status().is(expected));
 }
 String registration(Purchase p,String email){return "{\"email\":\""+email+"\",\"password\":\""+PASSWORD+"\",\"fullName\":\"Demo buyer\",\"millName\":\"Demo paid mill\",\"companyName\":\"Demo company\",\"purchaseId\":\""+p.id()+"\",\"purchaseToken\":\""+KEY+"\"}";}
 void checkout(Purchase p)throws Exception{mvc.perform(post("/api/v1/purchases/"+p.id()+"/checkout").header("X-Purchase-Token",KEY)).andExpect(status().isOk());}
 void paid(Purchase p)throws Exception{
  String body="{\"id\":\"evt_"+p.id().toString().replace("-", "")+"\",\"type\":\"checkout.session.completed\",\"api_version\":\"2025-06-30.basil\",\"livemode\":false,\"data\":{\"object\":{\"id\":\"cs_test_"+p.id().toString().replace("-","")+"\",\"metadata\":{\"molinex_checkout_key\":\""+p.id()+"\"}}}}";
  long now=Instant.now().getEpochSecond();var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec("whsec_fixture".getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
  String sig="t="+now+",v1="+HexFormat.of().formatHex(mac.doFinal((now+"."+body).getBytes(StandardCharsets.UTF_8)));
  mvc.perform(post("/api/v1/payments/stripe/webhook").header("Stripe-Signature",sig).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
 }
 @Test void signedWebhookThenRegistrationBindsExactlyOneMillAndPaidSubscription()throws Exception{
  var p=start();checkout(p);paid(p);paid(p);
  mvc.perform(get("/api/v1/purchases/"+p.id()).header("X-Purchase-Token",KEY)).andExpect(jsonPath("$.state").value("PAID"));
  var body=mvc.perform(post("/api/v1/registrations").contentType(MediaType.APPLICATION_JSON).content(registration(p,p.email()))).andDo(r->{if(r.getResolvedException()!=null)r.getResolvedException().printStackTrace();}).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  Number mill=JsonPath.read(body,"$.millId");
  assertEquals("ACTIVE",jdbc.queryForObject("select status from subscriptions where mill_id=?",String.class,mill));
  mvc.perform(post("/api/v1/registrations").contentType(MediaType.APPLICATION_JSON).content(registration(p,p.email()))).andExpect(status().isUnprocessableEntity());
  assertEquals(1,jdbc.queryForObject("select count(*) from subscriptions where mill_id=?",Integer.class,mill));
  var login=mvc.perform(post("/api/v1/tokens").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\""+p.email()+"\",\"password\":\""+PASSWORD+"\",\"millId\":"+mill+"}")).andDo(r->{if(r.getResolvedException()!=null)r.getResolvedException().printStackTrace();}).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  mvc.perform(get("/api/v1/subscriptions/current").header("Authorization","Bearer "+JsonPath.read(login,"$.token"))).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
  paid(p); // A duplicate after claim is routed to the normal tenant subscription path.
 }
 @Test void paidPurchaseCannotBeClaimedWithDifferentEmail()throws Exception{
  var p=start();checkout(p);paid(p);
  mvc.perform(post("/api/v1/registrations").contentType(MediaType.APPLICATION_JSON).content(registration(p,"other@buyer.test"))).andExpect(status().isUnprocessableEntity());
 }
 @Test void interruptionAfterIdentityReservationResumesWithoutDuplicatingAccountOrMill()throws Exception{
  var p=start();checkout(p);paid(p);var calls=new java.util.concurrent.atomic.AtomicInteger();
  doAnswer(c->{
   if(calls.incrementAndGet()==2)throw new PaymentGatewayException();
   return new PaymentSnapshot("sub_"+p.id().toString().replace("-",""),PaymentSnapshot.State.PAID,new SubscriptionPeriod(Instant.now().minusSeconds(60),Instant.now().plusSeconds(2592000)));
  }).when(gateway).snapshot(any(),any(),any());
  mvc.perform(post("/api/v1/registrations").contentType(MediaType.APPLICATION_JSON).content(registration(p,p.email()))).andExpect(status().is5xxServerError());
  assertEquals(1,jdbc.queryForObject("select count(*) from users where email=?",Integer.class,p.email()));
  long mills=jdbc.queryForObject("select count(*) from mills",Long.class);
  mvc.perform(post("/api/v1/registrations").contentType(MediaType.APPLICATION_JSON).content(registration(p,p.email()))).andExpect(status().isCreated());
  assertEquals(mills,jdbc.queryForObject("select count(*) from mills",Long.class));
  assertEquals(1,jdbc.queryForObject("select count(*) from users where email=?",Integer.class,p.email()));
 }
 @Test void registrationWithoutPurchaseAndUnsignedWebhookAreRejected()throws Exception{
  mvc.perform(post("/api/v1/registrations").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"unpaid@buyer.test\",\"password\":\""+PASSWORD+"\",\"fullName\":\"Buyer\",\"millName\":\"Mill\",\"companyName\":\"Company\"}")).andExpect(status().isBadRequest());
  mvc.perform(post("/api/v1/payments/stripe/webhook").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/v1/production-records")).andExpect(status().isUnauthorized());
 }

}
