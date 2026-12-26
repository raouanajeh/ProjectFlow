package tn.essat.projectflow.entity;

/** Priorités d'une tâche, avec leur poids pour le tri (la plus urgente d'abord). */
public enum TaskPriority {
    LOW(1),
    MEDIUM(2),
    HIGH(3),
    URGENT(4);

    private final int weight;

    TaskPriority(int weight) {
        this.weight = weight;
    }

    public int weight() {
        return weight;
    }
}
