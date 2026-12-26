package tn.essat.projectflow.service;

import java.time.LocalDate;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectMember;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.User;

/** Jeu d'objets métier partagé par les tests unitaires des services. */
final class TestFixtures {

    final User manager = user(1L, Role.PROJECT_MANAGER);
    final User member = user(2L, Role.TEAM_MEMBER);
    final User outsider = user(3L, Role.TEAM_MEMBER);
    final User admin = user(4L, Role.ADMIN);
    final Project project = new Project();
    final Task task = new Task();

    TestFixtures() {
        project.setId(10L);
        project.setName("Projet");
        project.setOwner(manager);
        project.setStatus(ProjectStatus.ACTIVE);
        project.setStartDate(LocalDate.now());
        project.setDeadline(LocalDate.now().plusDays(30));
        project.addMember(new ProjectMember(project, member));
        task.setId(100L);
        task.setTitle("Tâche");
        task.setProject(project);
        task.setCreatedBy(manager);
        task.setAssignee(member);
        project.getTasks().add(task);
    }

    static User user(Long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setFirstName("U");
        user.setLastName(String.valueOf(id));
        user.setEmail(id + "@test.tn");
        user.setRole(role);
        return user;
    }
}
