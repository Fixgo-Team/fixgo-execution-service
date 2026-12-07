package co.fixgo.execution.config;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import co.fixgo.execution.security.ApiSecurityErrorHandler;
import co.fixgo.execution.security.FixgoSecurityProperties;

/**
 * Configuracion de seguridad OAuth2 Resource Server (JWT Firebase) sin estado HTTP (RNF-15, RNF-29).
 * La autorizacion granular por rol y propiedad se aplica en la capa Service (RNF-16, RNF-19).
 */
@Configuration
@EnableConfigurationProperties(FixgoSecurityProperties.class)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ApiSecurityErrorHandler errorHandler,
            FixgoSecurityProperties properties) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter(properties))));
        return http.build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter(FixgoSecurityProperties properties) {
        Converter<Jwt, Collection<GrantedAuthority>> authorities = jwt -> {
            Object role = jwt.getClaims().get(properties.roleClaim());
            if (role instanceof String text && !text.isBlank()) {
                return List.of(new SimpleGrantedAuthority("ROLE_" + text.trim().toUpperCase(Locale.ROOT)));
            }
            return List.of();
        };
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
