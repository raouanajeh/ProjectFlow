package tn.essat.projectflow.common;

import java.util.Locale;

/** Utilitaires de manipulation de texte. */
public final class TextUtils {

    private static final String ELLIPSIS = "...";

    private TextUtils() {
    }

    /** Tronque le texte à maxLength caractères (points de suspension inclus). */
    public static String abbreviate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - ELLIPSIS.length()) + ELLIPSIS;
    }

    /** Vrai si le texte contient le terme, sans tenir compte de la casse. */
    public static boolean containsIgnoreCase(String text, String term) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT));
    }
}
