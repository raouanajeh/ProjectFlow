package tn.essat.projectflow.exception;

/** Action non autorisée pour l'utilisateur connecté (HTTP 403). */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
