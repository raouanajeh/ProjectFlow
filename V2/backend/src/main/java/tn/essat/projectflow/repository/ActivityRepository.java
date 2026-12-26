package tn.essat.projectflow.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.essat.projectflow.entity.Activity;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    @EntityGraph(attributePaths = {"actor", "project"})
    @Query("select a from Activity a order by a.createdAt desc, a.id desc")
    List<Activity> findRecent(Pageable page);

    @EntityGraph(attributePaths = {"actor", "project"})
    @Query("select a from Activity a where a.project.id in :ids order by a.createdAt desc, a.id desc")
    List<Activity> findRecentForProjects(@Param("ids") Collection<Long> projectIds, Pageable page);
}
