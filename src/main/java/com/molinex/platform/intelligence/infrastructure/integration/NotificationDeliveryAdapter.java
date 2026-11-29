package com.molinex.platform.intelligence.infrastructure.integration;
import com.molinex.platform.intelligence.application.outboundservices.NotificationPort;
import com.molinex.platform.intelligence.domain.model.aggregates.Alert;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.slf4j.*;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
/** Optional outbound integration. A missing endpoint does not simulate external delivery. */
@Component
public class NotificationDeliveryAdapter implements NotificationPort {
    private static final Logger log=LoggerFactory.getLogger(NotificationDeliveryAdapter.class);
    private final RestClient client;
    private final String endpoint;
    private final String token;
    public NotificationDeliveryAdapter(@Value("${molinex.notifications.url:}") String endpoint,
                                       @Value("${molinex.notifications.bearer-token:}") String token) {
        this.endpoint=endpoint;this.token=token;
        if (endpoint.isBlank()) { this.client=null; return; }
        var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client=RestClient.builder().requestFactory(factory).build();
    }
    public void sendOperationalAlert(Alert alert) {
        if(endpoint.isBlank()) { log.debug("External notification delivery is disabled"); return; }
        var request=client.post().uri(endpoint);
        if(!token.isBlank()) request.header("Authorization","Bearer "+token);
        request.body(Map.of("alertId",alert.getId().value(),"anomalyId",alert.getAnomalyId().value(),
                "priority",alert.getPriority().name(),"generatedAt",alert.getGeneratedAt().toString())).retrieve().toBodilessEntity();
    }
}
