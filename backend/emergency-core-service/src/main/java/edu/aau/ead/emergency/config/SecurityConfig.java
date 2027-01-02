package edu.aau.ead.emergency.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()

                        // Incidents (keep /mine BEFORE /* so it matches first!)
                        .requestMatchers(HttpMethod.POST, "/api/incidents").hasAnyRole("CITIZEN", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/incidents/mine").hasAnyRole("CITIZEN", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/incidents").hasAnyRole("DISPATCHER", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/incidents/*/review").hasAnyRole("DISPATCHER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/incidents/*/resolve").hasAnyRole("DISPATCHER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/incidents/*/history")
                        .hasAnyRole("CITIZEN", "DISPATCHER", "RESPONDER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/incidents/stats").hasAnyRole("DISPATCHER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/incidents/*")
                        .hasAnyRole("CITIZEN", "DISPATCHER", "RESPONDER", "ADMIN")

                        // Teams & Assignments (used starting Day 5)
                        .requestMatchers(HttpMethod.POST, "/api/teams").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/teams", "/api/teams/available")
                        .hasAnyRole("DISPATCHER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/assignments").hasAnyRole("DISPATCHER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/assignments/mine").hasAnyRole("RESPONDER", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/assignments/*/status")
                        .hasAnyRole("RESPONDER", "DISPATCHER", "ADMIN")

                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                )
                .build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    @Bean
    public JwtDecoder jwtDecoder(@Value("${app.jwt.secret}") String secret) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes (256 bits) for HS256");
        }
        SecretKey secretKey = new SecretKeySpec(keyBytes, "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }
}