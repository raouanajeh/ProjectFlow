package tn.essat.projectflow.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.essat.projectflow.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findAllByOrderByCreatedAtDesc();

    @Query("""
            select distinct p from Project p
            left join p.members m
            where p.owner.id = :userId or m.user.id = :userId
            order by p.createdAt desc
            """)
    List<Project> findVisibleForUser(@Param("userId") Long userId);
}
