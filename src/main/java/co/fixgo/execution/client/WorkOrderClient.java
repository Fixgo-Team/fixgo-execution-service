package co.fixgo.execution.client;

import java.time.Duration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Synchronous REST client toward work-order-service with a 2-second timeout (RNF-12).
 * Degrades gracefully when work-order integration is disabled or unavailable so report saving remains idempotent.
 */
@Component
public class WorkOrderClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(WorkOrderClient.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(2);

    private final boolean enabled;
    private final RestClient restClient;

    @Autowired
    public WorkOrderClient(
            @Value("${fixgo.work-order.enabled:false}") boolean enabled,
            @Value("${fixgo.work-order.base-url:http://localhost:8084}") String baseUrl) {
        this(enabled, buildRestClient(baseUrl));
    }

    WorkOrderClient(boolean enabled, RestClient restClient) {
        this.enabled = enabled;
        this.restClient = restClient;
    }

    private static RestClient buildRestClient(String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(TIMEOUT);
        requestFactory.setReadTimeout(TIMEOUT);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public boolean notifyReportRegistered(Long requestId, Long reportId, Integer cycle, boolean reopenedUnderWarranty) {
        if (!enabled) {
            return false;
        }
        try {
            restClient.post()
                    .uri("/api/requests/{requestId}/execution-report", requestId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "reportId", reportId,
                            "cycle", cycle,
                            "reopenedUnderWarranty", reopenedUnderWarranty))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientException ex) {
            LOGGER.warn("No se pudo notificar a work-order-service para la solicitud {} (ciclo {}): {}",
                    requestId, cycle, ex.getMessage());
            return false;
        }
    }
}
