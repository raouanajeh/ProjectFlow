package tn.essat.projectflow.common;

/** Calcul de pourcentages arrondis à l'entier. */
public final class Percentages {

    private static final double HUNDRED = 100.0;

    private Percentages() {
    }

    public static int of(long part, long total) {
        if (total == 0) {
            return 0;
        }
        return (int) Math.round(part * HUNDRED / total);
    }
}
