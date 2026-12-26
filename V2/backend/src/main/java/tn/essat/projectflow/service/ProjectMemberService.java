package tn.essat.projectflow.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.project.MemberResponse;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.ProjectMember;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.exception.ConflictException;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.mapper.ProjectMapper;
import tn.essat.projectflow.repository.ProjectMemberRepository;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.ProjectAccessPolicy;

/** Composition de l'équipe d'un projet (ajout et retrait de membres). */
@Service
@Transactional
public class ProjectMemberService {

    private static final String MEMBERS_DENIED = "Vous ne pouvez pas gérer les membres de ce projet";

    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final ProjectAccessPolicy accessPolicy;
    private final ProjectEventPublisher events;
    private final ProjectMapper projectMapper;

    public ProjectMemberService(ProjectMemberRepository memberRepository, UserRepository userRepository,
                                ProjectAccessPolicy accessPolicy, ProjectEventPublisher events,
                                ProjectMapper projectMapper) {
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.accessPolicy = accessPolicy;
        this.events = events;
        this.projectMapper = projectMapper;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(Long projectId) {
        Project project = accessPolicy.loadViewable(projectId);
        return project.getMembers().stream().map(member -> projectMapper.toMemberResponse(member, project)).toList();
    }

    public MemberResponse addMember(Long projectId, Long userId) {
        Project project = accessPolicy.loadManageable(projectId, MEMBERS_DENIED);
        User newMember = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
        if (!newMember.isActive()) {
            throw new BusinessRuleException("Impossible d'ajouter un compte désactivé");
        }
        if (memberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new ConflictException("Cet utilisateur est déjà membre du projet");
        }
        ProjectMember member = new ProjectMember(project, newMember);
        project.addMember(member);
        memberRepository.save(member);
        events.memberAdded(project, newMember, accessPolicy.currentUser());
        return projectMapper.toMemberResponse(member, project);
    }

    /** Retire le membre et désaffecte ses tâches dans ce projet. */
    public void removeMember(Long projectId, Long userId) {
        Project project = accessPolicy.loadManageable(projectId, MEMBERS_DENIED);
        ProjectMember member = memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Membre", userId));
        project.getTasks().stream()
                .filter(task -> task.isAssignedTo(member.getUser()))
                .forEach(task -> task.setAssignee(null));
        project.getMembers().remove(member);
        events.memberRemoved(project, member.getUser(), accessPolicy.currentUser());
    }
}
