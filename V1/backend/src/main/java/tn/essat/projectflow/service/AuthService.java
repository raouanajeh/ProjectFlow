package tn.essat.projectflow.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.auth.AuthResponse;
import tn.essat.projectflow.dto.auth.LoginRequest;
import tn.essat.projectflow.dto.auth.RegisterRequest;
import tn.essat.projectflow.entity.Role;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.ConflictException;
import tn.essat.projectflow.mapper.UserMapper;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.AuthenticatedUser;
import tn.essat.projectflow.security.JwtService;

/** Inscription et connexion des utilisateurs. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    /** Une inscription publique crée toujours un compte TEAM_MEMBER. */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Un compte existe déjà avec cet email");
        }
        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(email);
        user.setJobTitle(request.jobTitle());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.TEAM_MEMBER);
        User saved = userRepository.save(user);
        return buildResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.password()));
        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        User user = userRepository.findById(principal.getId()).orElseThrow();
        return buildResponse(user);
    }

    private AuthResponse buildResponse(User user) {
        String token = jwtService.generateToken(AuthenticatedUser.from(user));
        return AuthResponse.bearer(token, jwtService.getExpirationSeconds(), userMapper.toResponse(user));
    }
}
