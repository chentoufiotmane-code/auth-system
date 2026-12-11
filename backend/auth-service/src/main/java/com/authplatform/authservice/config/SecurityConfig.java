package com.authplatform.authservice.config;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    @Value("${app.cors-allowed-origins:http://localhost:4200,http://localhost:4201}")
    private String corsAllowedOrigins;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/public/**").permitAll()
                        .requestMatchers("/api/super-admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/professeur/**").hasRole("PROFESSEUR")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // Student-only endpoints: staff accounts must not access
                        // the student profile or candidature APIs.
                        .requestMatchers(
                                "/api/student/**",
                                "/api/candidatures",
                                "/api/candidatures/**")
                        .access(studentEndpointsAuthorization())
                        .requestMatchers(HttpMethod.POST, "/api/filieres/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/filieres/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/filieres/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth ->
                        oauth.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )
                        )
                );

        return http.build();
    }

    /**
     * Allows every authenticated user except staff accounts (professors and
     * admins) on student-only endpoints. Students have no dedicated realm role
     * today, so the rule is expressed as an exclusion rather than a role check.
     */
    private AuthorizationManager<RequestAuthorizationContext> studentEndpointsAuthorization() {
        return (authentication, context) -> {
            Collection<? extends GrantedAuthority> authorities =
                    authentication.get().getAuthorities();

            boolean anonymous = authorities.stream()
                    .map(GrantedAuthority::getAuthority)
                    .anyMatch("ROLE_ANONYMOUS"::equals);

            boolean staff = authorities.stream()
                    .map(GrantedAuthority::getAuthority)
                    .anyMatch(authority -> authority.equals("ROLE_PROFESSEUR")
                            || authority.equals("ROLE_ADMIN"));

            return new AuthorizationDecision(!anonymous && !staff);
        };
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(
                Arrays.stream(corsAllowedOrigins.split(","))
                        .map(String::trim)
                        .filter(origin -> !origin.isEmpty())
                        .toList()
        );

        config.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );
        config.setAllowedHeaders(
                List.of("Authorization", "Content-Type")
        );
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess =
                    jwt.getClaim("realm_access");

            if (realmAccess == null) {
                return List.<GrantedAuthority>of();
            }

            Object rolesObject = realmAccess.get("roles");

            if (!(rolesObject instanceof Collection<?> roles)) {
                return List.<GrantedAuthority>of();
            }

            return roles.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .map(role -> new SimpleGrantedAuthority(
                            "ROLE_" + role))
                    .collect(Collectors.toList());
        });

        return converter;
    }
}
