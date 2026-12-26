package tn.essat.projectflow.entity;

/**
 * Statuts d'une tâche. Chaque statut porte ses propres règles (au lieu d'un switch dans les services),
 * ce qui permet d'ajouter un statut sans modifier le code appelant (principe ouvert/fermé).
 */
public enum TaskStatus {
    TODO(false),
    IN_PROGRESS(false),
    REVIEW(false),
    DONE(true);

    private final boolean completed;

    TaskStatus(boolean completed) {
        this.completed = completed;
    }

    /** Vrai si la tâche est considérée comme terminée (date de fin renseignée). */
    public boolean isCompleted() {
        return completed;
    }

    /** Seul le responsable du projet peut placer une tâche dans un statut terminal. */
    public boolean requiresManagerApproval() {
        return completed;
    }
}
