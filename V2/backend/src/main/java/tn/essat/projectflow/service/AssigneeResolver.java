package tn.essat.projectflow.service;

import org.springframework.stereotype.Component;
import tn.essat.projectflow.entity.Project;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.repository.UserRepository;

/** Règles d'affectation d'une tâche (utilisées à la création, à la modification et à l'affectation). */
@Component
public class AssigneeResolver {

    private final UserRepository userRepository;

    public AssigneeResolver(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Retourne l'utilisateur affectable, ou null si aucun identifiant n'est fourni. */
    public User resolve(Project project, Long assigneeId) {
        if (assigneeId == null) {
            return null;
        }
        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", assigneeId));
        if (!project.acceptsAssignee(assignee)) {
            throw new BusinessRuleException("La tâche doit être affectée à un membre du projet");
        }
        if (!assignee.isActive()) {
            throw new BusinessRuleException("Impossible d'affecter une tâche à un compte désactivé");
        }
        return assignee;
    }
}
