package tn.essat.projectflow.exception;

/** Violation d'une règle métier (HTTP 400). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
