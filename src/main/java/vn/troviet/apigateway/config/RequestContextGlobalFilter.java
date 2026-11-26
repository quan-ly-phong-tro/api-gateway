package vn.troviet.apigateway.config;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;
import vn.troviet.apigateway.dto.response.ApiResponse;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

@Component
public class RequestContextGlobalFilter implements GlobalFilter, Ordered {

    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final String ROLE_HEADER = "X-Role";
    private static final Pattern REQUEST_ID_FORMAT = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,63}");

    private final ObjectMapper objectMapper;

    public RequestContextGlobalFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String requestId = requestId(exchange.getRequest().getHeaders());
        exchange.getResponse().beforeCommit(() -> {
            exchange.getResponse().getHeaders().set(REQUEST_ID_HEADER, requestId);
            return Mono.empty();
        });

        Route route = exchange.getRequiredAttribute(GATEWAY_ROUTE_ATTR);
        if (Boolean.parseBoolean(String.valueOf(route.getMetadata().get("requires-role"))) && !hasPermission(exchange)) {
            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
            byte[] body = objectMapper.writeValueAsBytes(
                    ApiResponse.failure("FORBIDDEN", "Vai trò không có quyền thực hiện yêu cầu."));
            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
        }

        var request = exchange.getRequest().mutate().headers(headers -> headers.set(REQUEST_ID_HEADER, requestId)).build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    private boolean hasPermission(ServerWebExchange exchange) {
        List<String> roles = exchange.getRequest().getHeaders().getOrEmpty(ROLE_HEADER);
        if (roles.size() != 1) {
            return false;
        }

        String role = roles.getFirst();
        HttpMethod method = exchange.getRequest().getMethod();
        return "ROLE_LANDLORD".equals(role)
                || ("ROLE_TENANT".equals(role) && (HttpMethod.GET.equals(method) || HttpMethod.HEAD.equals(method)));
    }

    private String requestId(HttpHeaders headers) {
        List<String> requestIds = headers.getOrEmpty(REQUEST_ID_HEADER);
        if (requestIds.size() == 1 && REQUEST_ID_FORMAT.matcher(requestIds.getFirst()).matches()) {
            return requestIds.getFirst();
        }
        return UUID.randomUUID().toString();
    }
}
