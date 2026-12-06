package vn.troviet.apigateway.client;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import vn.troviet.apigateway.dto.response.ApiResponse;
import vn.troviet.apigateway.exception.DashboardUpstreamUnavailableException;

@Component
public class DashboardClient {

    private static final Logger log = LoggerFactory.getLogger(DashboardClient.class);
    private final WebClient webClient;

    public DashboardClient(@LoadBalanced WebClient.Builder builder) {
        this.webClient = builder.build();
    }

    public Mono<List<Room>> rooms(String accessToken, String requestId) {
        return read("http://room-service/api/v1/rooms", accessToken, requestId, new ParameterizedTypeReference<>() {});
    }

    public Mono<List<Contract>> contracts(String accessToken, String requestId) {
        return read("http://tenant-contract-service/api/v1/contracts", accessToken, requestId, new ParameterizedTypeReference<>() {});
    }

    public Mono<List<Bill>> bills(String accessToken, String requestId) {
        return read("http://billing-service/api/v1/bills", accessToken, requestId, new ParameterizedTypeReference<>() {});
    }

    private <T> Mono<List<T>> read(String uri, String accessToken, String requestId,
                                  ParameterizedTypeReference<ApiResponse<List<T>>> responseType) {
        return webClient.get()
                .uri(uri)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .header("X-Request-Id", requestId)
                .retrieve()
                .bodyToMono(responseType)
                .filter(response -> response.success() && response.data() != null)
                .map(ApiResponse::data)
                .switchIfEmpty(Mono.error(new IllegalStateException("Missing service response.")))
                .onErrorMap(error -> {
                    log.warn("Dashboard request {} failed for {} ({})", requestId, uri, error.getClass().getSimpleName());
                    return new DashboardUpstreamUnavailableException(error);
                });
    }

    public record Room(UUID id) {
    }

    public record Contract(UUID roomId, LocalDate startsOn) {
    }

    public record Bill(YearMonth billingMonth, BigDecimal total) {
    }
}
