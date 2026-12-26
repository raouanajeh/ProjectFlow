package tn.essat.projectflow.repository.spec;

import jakarta.persistence.criteria.Path;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.data.jpa.domain.Specification;
import tn.essat.projectflow.dto.task.TaskFilter;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskStatus;

/**
 * Critères de recherche des tâches, traduits en requête SQL par JPA (le filtrage
 * ne se fait plus en mémoire avec des if imbriqués comme en v1).
 */
public final class TaskSpecifications {

    private static final String PROJECT = "project";
    private static final String DUE_DATE = "dueDate";
    private static final String STATUS = "status";
    private static final String ID = "id";

    private TaskSpecifications() {
    }

    /** Combine les critères renseignés du filtre ; un critère absent (null) est ignoré. */
    public static Specification<Task> matching(TaskFilter filter, Collection<Long> visibleProjectIds, LocalDate today) {
        List<Specification<Task>> criteria = Stream.of(
                        inProjects(visibleProjectIds),
                        filter.hasSearch() ? textContains(filter.search()) : null,
                        equalTo(filter.status(), STATUS),
                        equalTo(filter.priority(), "priority"),
                        equalTo(filter.projectId(), PROJECT, ID),
                        equalTo(filter.assigneeId(), "assignee", ID),
                        dueOnOrAfter(filter.dueFrom()),
                        dueOnOrBefore(filter.dueTo()),
                        filter.onlyOverdue() ? overdue(today) : null)
                .filter(Objects::nonNull)
                .toList();
        return Specification.allOf(criteria);
    }

    /** Égalité sur un attribut (éventuellement imbriqué, ex. project.id) ; null si aucune valeur. */
    static Specification<Task> equalTo(Object value, String... path) {
        if (value == null) {
            return null;
        }
        return (root, query, cb) -> {
            Path<Object> attribute = root.get(path[0]);
            for (int i = 1; i < path.length; i++) {
                attribute = attribute.get(path[i]);
            }
            return cb.equal(attribute, value);
        };
    }

    static Specification<Task> dueOnOrAfter(LocalDate date) {
        return date == null ? null : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get(DUE_DATE), date);
    }

    static Specification<Task> dueOnOrBefore(LocalDate date) {
        return date == null ? null : (root, query, cb) -> cb.lessThanOrEqualTo(root.get(DUE_DATE), date);
    }

    static Specification<Task> inProjects(Collection<Long> projectIds) {
        return (root, query, cb) -> root.get(PROJECT).get(ID).in(projectIds);
    }

    static Specification<Task> textContains(String term) {
        String pattern = "%" + term.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern),
                cb.like(cb.lower(root.get("description")), pattern));
    }

    static Specification<Task> overdue(LocalDate today) {
        return (root, query, cb) -> cb.and(
                cb.lessThan(root.get(DUE_DATE), today),
                cb.notEqual(root.get(STATUS), TaskStatus.DONE));
    }
}
