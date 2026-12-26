package tn.essat.projectflow.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.essat.projectflow.entity.Activity;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    List<Activity> findTop10ByOrderByCreatedAtDescIdDesc();

    List<Activity> findTop10ByProjectIdInOrderByCreatedAtDescIdDesc(Collection<Long> projectIds);
}
