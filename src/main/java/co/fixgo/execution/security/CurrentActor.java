package co.fixgo.execution.security;

import java.util.Arrays;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Representa al actor autenticado extraido del JWT validado por Spring Security (OWASP A01).
 */
public record CurrentActor(Long userId, ActorRole role) {

    public boolean is(ActorRole expected) {
        return role == expected;
    }

    public boolean hasAnyRole(ActorRole... allowed) {
        return Arrays.asList(allowed).contains(role);
    }

    /**
     * Exige que el actor autenticado posea alguno de los roles permitidos (RNF-16).
     */
    public void requireRole(ActorRole... allowed) {
        if (!hasAnyRole(allowed)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta accion.");
        }
    }

    /**
     * Exige que el actor tenga un rol con acceso global o sea propietario directo del recurso (RNF-19).
     */
    public void requireOwnerOrRoles(Long ownerUserId, ActorRole ownerRole, ActorRole... bypassRoles) {
        if (hasAnyRole(bypassRoles)) {
            return;
        }
        if (role == ownerRole && ownerUserId != null && ownerUserId.equals(userId)) {
            return;
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "No tienes permiso para operar sobre este recurso.");
    }
}
