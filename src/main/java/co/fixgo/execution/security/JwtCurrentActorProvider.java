package co.fixgo.execution.security;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Obtiene el identificador numerico y el rol del JWT validado en SecurityContextHolder.
 */
@Component
public class JwtCurrentActorProvider implements CurrentActorProvider {

    private final FixgoSecurityProperties properties;

    public JwtCurrentActorProvider(FixgoSecurityProperties properties) {
        this.properties = properties;
    }

    @Override
    public CurrentActor current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            throw new AuthenticationCredentialsNotFoundException("No hay un token JWT valido en la solicitud.");
        }
        Jwt jwt = token.getToken();
        return new CurrentActor(extractUserId(jwt), extractRole(jwt));
    }

    private Long extractUserId(Jwt jwt) {
        Object claim = jwt.getClaims().get(properties.userIdClaim());
        try {
            if (claim instanceof Number number) {
                return number.longValue();
            }
            if (claim instanceof String text && !text.isBlank()) {
                return Long.valueOf(text.trim());
            }
        } catch (NumberFormatException ignored) {
            // Se rechaza abajo igual que un claim ausente.
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El token no identifica una cuenta valida de FixGo.");
    }

    private ActorRole extractRole(Jwt jwt) {
        Object claim = jwt.getClaims().get(properties.roleClaim());
        if (claim instanceof String text && !text.isBlank()) {
            try {
                return ActorRole.valueOf(text.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // Se rechaza abajo por rol desconocido.
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El token no contiene un rol valido.");
    }
}
