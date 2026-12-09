package vn.troviet.apigateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtGrantedAuthoritiesConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;
import vn.troviet.apigateway.dto.response.ApiResponse;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    private static final String[] ROOMS = {"/api/v1/rooms", "/api/v1/rooms/**"};
    private static final String[] CONTRACTS_AND_BILLS = {
            "/api/v1/contracts", "/api/v1/contracts/**", "/api/v1/bills", "/api/v1/bills/**"
    };

    @Bean
    SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http, ObjectMapper mapper) {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");
        var converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new ReactiveJwtGrantedAuthoritiesConverterAdapter(roles));

        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .requestCache(ServerHttpSecurity.RequestCacheSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(access -> access
                        .pathMatchers("/actuator/health", "/openapi/**", "/swagger-ui.html", "/swagger-ui/**",
                                "/webjars/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        .pathMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/refresh",
                                "/api/v1/auth/logout").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/v1/auth/me").authenticated()
                        .pathMatchers(HttpMethod.GET, "/api/v1/admin/summary").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/dashboard/summary").hasRole("LANDLORD")
                        .pathMatchers(HttpMethod.HEAD, "/api/v1/dashboard/summary").hasRole("LANDLORD")
                        .pathMatchers(ROOMS).hasRole("LANDLORD")
                        .pathMatchers("/api/v1/tenant-profiles", "/api/v1/tenant-profiles/**").hasRole("LANDLORD")
                        .pathMatchers(HttpMethod.GET, CONTRACTS_AND_BILLS).hasAnyRole("LANDLORD", "TENANT")
                        .pathMatchers(HttpMethod.HEAD, CONTRACTS_AND_BILLS).hasAnyRole("LANDLORD", "TENANT")
                        .pathMatchers(HttpMethod.POST, "/api/v1/contracts", "/api/v1/bills").hasRole("LANDLORD")
                        .anyExchange().denyAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((exchange, error) -> unauthorized(exchange, mapper))
                        .accessDeniedHandler((exchange, error) -> reject(exchange, mapper, HttpStatus.FORBIDDEN,
                                "FORBIDDEN", "Tài khoản không có quyền thực hiện yêu cầu.")))
                .oauth2ResourceServer(server -> server
                        .authenticationEntryPoint((exchange, error) -> unauthorized(exchange, mapper))
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    private static Mono<Void> unauthorized(ServerWebExchange exchange, ObjectMapper mapper) {
        exchange.getResponse().getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return reject(exchange, mapper, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Cần token truy cập hợp lệ.");
    }

    private static Mono<Void> reject(ServerWebExchange exchange, ObjectMapper mapper, HttpStatus status,
                                     String code, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = mapper.writeValueAsBytes(ApiResponse.failure(code, message));
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }
}
