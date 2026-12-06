package vn.troviet.apigateway.service;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import vn.troviet.apigateway.client.DashboardClient;
import vn.troviet.apigateway.dto.response.DashboardSummaryResponse;
import vn.troviet.apigateway.mapper.DashboardSummaryMapper;

@Service
public class DashboardService {

    private static final ZoneId BILLING_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final DashboardClient client;
    private final DashboardSummaryMapper mapper;

    public DashboardService(DashboardClient client, DashboardSummaryMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    public Mono<DashboardSummaryResponse> summary(String accessToken, String requestId) {
        LocalDate today = LocalDate.now(BILLING_ZONE);
        return Mono.zip(
                client.rooms(accessToken, requestId),
                client.contracts(accessToken, requestId),
                client.bills(accessToken, requestId)
        ).map(snapshot -> mapper.toResponse(today, snapshot.getT1(), snapshot.getT2(), snapshot.getT3()));
    }
}
