package vn.troviet.apigateway.config;

import java.io.IOException;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;

@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    @Bean
    ReactiveJwtDecoder jwtDecoder(
            @Value("${troviet.jwt.public-key:file:./secrets/jwt-public.pem}") Resource publicKey,
            @Value("${troviet.jwt.issuer:urn:troviet:auth}") String issuer,
            @Value("${troviet.jwt.audience:troviet-api}") String audience
    ) throws IOException {
        try (var key = publicKey.getInputStream()) {
            var decoder = NimbusReactiveJwtDecoder.withPublicKey(RsaKeyConverters.x509().convert(key)).build();
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                    JwtValidators.createDefaultWithIssuer(issuer),
                    jwt -> {
                        String role = jwt.getClaimAsString("role");
                        if (jwt.getExpiresAt() != null && jwt.getAudience() != null && jwt.getAudience().contains(audience)
                                && validSubject(jwt.getSubject())
                                && ("LANDLORD".equals(role) || "TENANT".equals(role) || "ADMIN".equals(role))) {
                            return OAuth2TokenValidatorResult.success();
                        }
                        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid access token claims.", null));
                    }
            ));
            return decoder;
        }
    }

    private static boolean validSubject(String subject) {
        try {
            return subject != null && UUID.fromString(subject).toString().equals(subject);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
