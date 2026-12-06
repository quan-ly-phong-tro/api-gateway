package vn.troviet.apigateway.config;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
public class RequestContextWebFilter implements WebFilter, Ordered {

    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final Pattern REQUEST_ID_FORMAT = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,63}");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String requestId = requestId(exchange.getRequest().getHeaders());
        exchange.getResponse().beforeCommit(() -> {
            exchange.getResponse().getHeaders().set(REQUEST_ID_HEADER, requestId);
            return Mono.empty();
        });

        var request = exchange.getRequest().mutate().headers(headers -> {
            headers.remove("X-Role");
            headers.remove("X-Active-Role");
            headers.set(REQUEST_ID_HEADER, requestId);
        }).build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    private String requestId(HttpHeaders headers) {
        List<String> requestIds = headers.getOrEmpty(REQUEST_ID_HEADER);
        if (requestIds.size() == 1 && REQUEST_ID_FORMAT.matcher(requestIds.getFirst()).matches()) {
            return requestIds.getFirst();
        }
        return UUID.randomUUID().toString();
    }
}
