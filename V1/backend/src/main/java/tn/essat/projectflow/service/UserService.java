package tn.essat.projectflow.service;

import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.user.ChangePasswordRequest;
import tn.essat.projectflow.dto.user.CreateUserRequest;
import tn.essat.projectflow.dto.user.UpdateProfileRequest;
import tn.essat.projectflow.dto.user.UserResponse;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.BusinessRuleException;
import tn.essat.projectflow.exception.ConflictException;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.mapper.UserMapper;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.CurrentUserService;

/** Gestion des comptes utilisateurs et du profil. */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       CurrentUserService currentUserService, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserService = currentUserService;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentProfile() {
        return userMapper.toResponse(currentUserService.getCurrentUser());
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(String search) {
        String term = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return userRepository.findAllByOrderByLastNameAscFirstNameAsc().stream()
                .filter(user -> term.isEmpty() || matches(user, term))
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return userMapper.toResponse(findUser(id));
    }

    @Transactional
    public UserResponse updateProfile(UpdateProfileRequest request) {
        User user = currentUserService.getCurrentUser();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setJobTitle(request.jobTitle());
        return userMapper.toResponse(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = currentUserService.getCurrentUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("Le mot de passe actuel est incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Un compte existe déjà avec cet email");
        }
        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(email);
        user.setJobTitle(request.jobTitle());
        user.setRole(request.role());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateRole(Long id, Role role) {
        User user = findUser(id);
        if (user.getId().equals(currentUserService.getCurrentUserId())) {
            throw new BusinessRuleException("Vous ne pouvez pas modifier votre propre rôle");
        }
        user.setRole(role);
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateStatus(Long id, boolean active) {
        User user = findUser(id);
        if (user.getId().equals(currentUserService.getCurrentUserId())) {
            throw new BusinessRuleException("Vous ne pouvez pas désactiver votre propre compte");
        }
        user.setActive(active);
        return userMapper.toResponse(user);
    }

    private User findUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur", id));
    }

    private boolean matches(User user, String term) {
        return user.getFullName().toLowerCase(Locale.ROOT).contains(term)
                || user.getEmail().toLowerCase(Locale.ROOT).contains(term);
    }
}
