package vn.troviet.apigateway.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import vn.troviet.apigateway.dto.response.ApiResponse;
import vn.troviet.apigateway.dto.response.DashboardSummaryResponse;
import vn.troviet.apigateway.service.DashboardService;

@RestController
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/dashboard/summary")
    public Mono<ResponseEntity<ApiResponse<DashboardSummaryResponse>>> summary(
            @AuthenticationPrincipal Jwt jwt, @RequestHeader("X-Request-Id") String requestId
    ) {
        return service.summary(jwt.getTokenValue(), requestId)
                .map(summary -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success(summary)));
    }
}
