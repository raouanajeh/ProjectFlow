package tn.essat.projectflow.mapper;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;
import tn.essat.projectflow.common.Percentages;
import tn.essat.projectflow.dto.project.MemberResponse;
import tn.essat.projectflow.dto.project.ProjectResponse;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectMember;
import tn.essat.projectflow.entity.User;

/** Conversion des projets et de leurs membres en DTO. */
@Component
public class ProjectMapper {

    private final UserMapper userMapper;
    private final Clock clock;

    public ProjectMapper(UserMapper userMapper, Clock clock) {
        this.userMapper = userMapper;
        this.clock = clock;
    }

    public ProjectResponse toResponse(Project project) {
        long total = project.getTasks().size();
        long completed = project.countCompletedTasks();
        List<MemberResponse> members = project.getMembers().stream()
                .map(member -> toMemberResponse(member, project))
                .toList();
        return new ProjectResponse(project.getId(), project.getName(), project.getDescription(),
                project.getStartDate(), project.getDeadline(), project.getStatus(),
                userMapper.toSummary(project.getOwner()), members, total, completed,
                Percentages.of(completed, total), project.isOverdue(LocalDate.now(clock)), project.getCreatedAt());
    }

    public MemberResponse toMemberResponse(ProjectMember member, Project project) {
        User user = member.getUser();
        long assigned = project.getTasks().stream().filter(task -> task.isAssignedTo(user)).count();
        return new MemberResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                user.getJobTitle(), member.getJoinedAt(), assigned);
    }
}
