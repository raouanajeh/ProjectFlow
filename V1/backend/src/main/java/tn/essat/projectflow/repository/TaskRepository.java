package tn.essat.projectflow.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.essat.projectflow.entity.Task;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    List<Task> findByProjectIdIn(Collection<Long> projectIds);

    List<Task> findByAssigneeId(Long assigneeId);
}
