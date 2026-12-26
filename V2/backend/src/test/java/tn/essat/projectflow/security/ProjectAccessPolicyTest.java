package tn.essat.projectflow.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectMember;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.Task;
import tn.essat.projectflow.entity.TaskStatus;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.ForbiddenOperationException;

class ProjectAccessPolicyTest {

    private final ProjectAccessPolicy policy = new ProjectAccessPolicy(null, null);

    private static User user(long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        user.setFirstName("U");
        user.setLastName(String.valueOf(id));
        return user;
    }

    private final User owner = user(1, Role.PROJECT_MANAGER);
    private final User otherManager = user(2, Role.PROJECT_MANAGER);
    private final User member = user(3, Role.TEAM_MEMBER);
    private final User admin = user(4, Role.ADMIN);
    private final Project project = project();

    private Project project() {
        Project p = new Project();
        p.setOwner(owner);
        p.setDeadline(LocalDate.now());
        p.addMember(new ProjectMember(p, member));
        return p;
    }

    @Test
    void viewRights() {
        assertThat(policy.canView(owner, project)).isTrue();
        assertThat(policy.canView(member, project)).isTrue();
        assertThat(policy.canView(admin, project)).isTrue();
        assertThat(policy.canView(otherManager, project)).isFalse();
    }

    @Test
    void manageRights() {
        assertThat(policy.canManage(owner, project)).isTrue();
        assertThat(policy.canManage(admin, project)).isTrue();
        assertThat(policy.canManage(member, project)).isFalse();
        assertThat(policy.canManage(otherManager, project)).isFalse();
    }

    @Test
    void statusRules() {
        Task task = new Task();
        task.setProject(project);
        task.setAssignee(member);
        assertThatCode(() -> policy.requireStatusParticipant(member, task)).doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.requireStatusParticipant(otherManager, task))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> policy.requireApproval(member, task, TaskStatus.DONE))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatCode(() -> policy.requireApproval(member, task, TaskStatus.REVIEW)).doesNotThrowAnyException();
        assertThatCode(() -> policy.requireApproval(owner, task, TaskStatus.DONE)).doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.requireProjectCreator(member)).isInstanceOf(ForbiddenOperationException.class);
    }
}
