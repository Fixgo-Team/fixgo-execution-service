package co.fixgo.execution.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Propiedades configurables de claims JWT para alinear identidad y rol entre microservicios.
 */
@ConfigurationProperties(prefix = "fixgo.security")
public record FixgoSecurityProperties(
        @DefaultValue("userId") String userIdClaim,
        @DefaultValue("role") String roleClaim) {
}
