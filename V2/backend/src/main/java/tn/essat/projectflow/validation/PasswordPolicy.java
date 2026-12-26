package tn.essat.projectflow.validation;

/** Règles partagées de validation des mots de passe. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 72;
    public static final String PATTERN = "^(?=.*[A-Za-z])(?=.*\\d).+$";
    public static final String MESSAGE = "Le mot de passe doit contenir au moins une lettre et un chiffre";

    private PasswordPolicy() {
    }
}
