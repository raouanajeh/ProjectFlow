package tn.essat.projectflow.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectMember;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.User;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProjectRepositoryTest {

    @Autowired
    private ProjectRepository projectRepository;
    @Autowired
    private UserRepository userRepository;

    private User user(String email, Role role) {
        User user = new User();
        user.setFirstName("Test");
        user.setLastName(email);
        user.setEmail(email);
        user.setRole(role);
        user.setPasswordHash("hash");
        return userRepository.save(user);
    }

    private Project project(String name, User owner) {
        Project project = new Project();
        project.setName(name);
        project.setStartDate(LocalDate.now());
        project.setDeadline(LocalDate.now().plusDays(5));
        project.setOwner(owner);
        return project;
    }

    @Test
    void findVisibleForUserReturnsOwnedAndMemberProjectsWithoutDuplicates() {
        User owner = user("owner@test.tn", Role.PROJECT_MANAGER);
        User member = user("member@test.tn", Role.TEAM_MEMBER);
        User other = user("other@test.tn", Role.TEAM_MEMBER);

        Project shared = project("Partagé", owner);
        shared.addMember(new ProjectMember(shared, member));
        shared.addMember(new ProjectMember(shared, other));
        projectRepository.save(shared);
        projectRepository.save(project("Privé", owner));

        assertThat(projectRepository.findVisibleForUser(owner.getId())).hasSize(2);
        assertThat(projectRepository.findVisibleForUser(member.getId()))
                .extracting(Project::getName).containsExactly("Partagé");
        assertThat(userRepository.findByEmailIgnoreCase("OWNER@test.tn")).isPresent();
    }
}
