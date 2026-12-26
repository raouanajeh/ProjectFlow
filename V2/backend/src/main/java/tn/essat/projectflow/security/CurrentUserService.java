package tn.essat.projectflow.security;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.repository.UserRepository;

/** Donne accès à l'utilisateur connecté (entité JPA). */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser principal)) {
            throw new AuthenticationCredentialsNotFoundException("Aucun utilisateur connecté");
        }
        return principal.getId();
    }

    public User getCurrentUser() {
        Long id = getCurrentUserId();
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur", id));
    }
}
