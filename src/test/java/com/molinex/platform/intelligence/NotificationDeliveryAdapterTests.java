package com.molinex.platform.intelligence;

import com.molinex.platform.intelligence.domain.model.aggregates.Alert;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.infrastructure.integration.NotificationDeliveryAdapter;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.web.client.RestClientResponseException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

class NotificationDeliveryAdapterTests {
    private HttpServer server;
    private final LinkedBlockingQueue<Request> requests = new LinkedBlockingQueue<>();
    private volatile int responseStatus = 200;
    private String endpoint;
    private record Request(String method, String authorization, String body) {}

    @BeforeEach void startReceiver() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/alerts", exchange -> {
            try (exchange) {
                requests.add(new Request(exchange.getRequestMethod(),
                        exchange.getRequestHeaders().getFirst("Authorization"),
                        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
                exchange.sendResponseHeaders(responseStatus, -1);
            }
        });
        server.start();
        endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/alerts";
    }

    @AfterEach void stopReceiver() { server.stop(0); }

    private Alert alert() {
        return new Alert(new AlertId(7L), new OperationalAnomalyId(3L), AlertPriority.HIGH,
                Instant.parse("2026-11-28T12:00:00Z"), AlertStatus.OPEN);
    }

    @Test void sendsAuthenticatedHttpPayload() throws Exception {
        new NotificationDeliveryAdapter(endpoint, "public-test-fixture-only-credential").sendOperationalAlert(alert());
        var request = requests.poll(2, TimeUnit.SECONDS);
        assertNotNull(request);
        assertEquals("POST", request.method());
        assertEquals("Bearer public-test-fixture-only-credential", request.authorization());
        assertTrue(request.body().contains("\"alertId\":7"));
        assertTrue(request.body().contains("\"anomalyId\":3"));
        assertTrue(request.body().contains("\"priority\":\"HIGH\""));
        assertTrue(request.body().contains("\"generatedAt\":\"2026-11-28T12:00:00Z\""));
    }

    @Test void disabledEndpointDoesNotAttemptDelivery() {
        assertDoesNotThrow(() -> new NotificationDeliveryAdapter("", "").sendOperationalAlert(alert()));
        assertTrue(requests.isEmpty());
    }

    @Test void externalFailurePropagatesWithoutChangingTheAlertOrRetrying() {
        responseStatus = 503;
        var alert = alert();
        var adapter = new NotificationDeliveryAdapter(endpoint, "public-test-fixture-only-credential");
        assertThrows(RestClientResponseException.class, () -> adapter.sendOperationalAlert(alert));
        assertEquals(AlertStatus.OPEN, alert.getStatus());
        assertEquals(new AlertId(7L), alert.getId());
        assertEquals(1, requests.size());
    }
}
