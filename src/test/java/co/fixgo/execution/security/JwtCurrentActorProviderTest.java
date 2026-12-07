package co.fixgo.execution.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

class JwtCurrentActorProviderTest {

    private final JwtCurrentActorProvider provider = new JwtCurrentActorProvider(
            new FixgoSecurityProperties("userId", "role"));

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void currentExtractsUserIdAndRoleFromJwtClaims() {
        Jwt jwt = Jwt.withTokenValue("token-ok")
                .header("alg", "RS256")
                .claim("userId", 50L)
                .claim("role", "provider")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));

        CurrentActor actor = provider.current();

        assertEquals(50L, actor.userId());
        assertEquals(ActorRole.PROVIDER, actor.role());
    }

    @Test
    void currentRejectsMissingOrInvalidClaims() {
        assertThrows(AuthenticationCredentialsNotFoundException.class, provider::current);

        Jwt missingRole = Jwt.withTokenValue("token-bad")
                .header("alg", "RS256")
                .claim("userId", "50")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(missingRole, List.of()));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, provider::current);
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}
