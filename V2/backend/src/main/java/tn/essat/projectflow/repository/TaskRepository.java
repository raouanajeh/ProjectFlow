package tn.essat.projectflow.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskPriority;
import tn.essat.projectflow.entity.TaskStatus;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    /** Recherche filtrée : projet, affecté et créateur chargés en une seule requête. */
    @Override
    @EntityGraph(attributePaths = {"project", "assignee", "createdBy"})
    List<Task> findAll(Specification<Task> specification);

    List<Task> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    List<Task> findByProjectIdIn(Collection<Long> projectIds);

    List<Task> findByAssigneeId(Long assigneeId);

    long countByProjectIdIn(Collection<Long> projectIds);

    long countByProjectIdInAndStatus(Collection<Long> projectIds, TaskStatus status);

    long countByProjectIdInAndStatusNotAndDueDateBefore(Collection<Long> projectIds, TaskStatus status,
                                                        LocalDate date);

    long countByProjectIdInAndStatusNotAndAssigneeId(Collection<Long> projectIds, TaskStatus status,
                                                     Long assigneeId);

    @Query("select t.status as key, count(t) as total from Task t where t.project.id in :ids group by t.status")
    List<StatusCount> countByStatus(@Param("ids") Collection<Long> projectIds);

    @Query("select t.priority as key, count(t) as total from Task t where t.project.id in :ids group by t.priority")
    List<PriorityCount> countByPriority(@Param("ids") Collection<Long> projectIds);

    @EntityGraph(attributePaths = {"project", "assignee", "createdBy"})
    @Query("""
            select t from Task t
            where t.project.id in :ids and t.status <> :excluded and t.dueDate between :from and :to
            order by t.dueDate asc
            """)
    List<Task> findUpcoming(@Param("ids") Collection<Long> projectIds, @Param("excluded") TaskStatus excluded,
                            @Param("from") LocalDate from, @Param("to") LocalDate to, Pageable page);

    /** Projection : nombre de tâches par statut. */
    interface StatusCount {
        TaskStatus getKey();

        long getTotal();
    }

    /** Projection : nombre de tâches par priorité. */
    interface PriorityCount {
        TaskPriority getKey();

        long getTotal();
    }
}
