package co.fixgo.execution.security;

/**
 * Provee la identidad del actor autenticado en la peticion actual.
 */
public interface CurrentActorProvider {

    CurrentActor current();
}
