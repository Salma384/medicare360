package ma.upf.medicare.gateway.security;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

/** S-03 : le Gateway refuse toute requete sans jeton Keycloak valide. */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain securite(ServerHttpSecurity http,
            @Value("${medicare.security.enabled:true}") boolean active,
            @Value("${medicare.security.issuer:http://localhost:8180/realms/medicare}") String issuer,
            @Value("${medicare.security.jwks:http://keycloak:8080/realms/medicare/protocol/openid-connect/certs}") String jwks) {
        http.csrf(csrf -> csrf.disable());
        if (!active) {
            return http.authorizeExchange(a -> a.anyExchange().permitAll()).build();
        }
        NimbusReactiveJwtDecoder decodeur = NimbusReactiveJwtDecoder.withJwkSetUri(jwks).build();
        decodeur.setJwtValidator(new DelegatingOAuth2TokenValidator<Jwt>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new JwtClaimValidator<List<String>>("aud", aud -> aud != null && aud.contains("medicare-api"))));
        return http.authorizeExchange(a -> a
                        .pathMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus",
                                "/fallback/**").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtDecoder(decodeur)))
                .build();
    }
}
