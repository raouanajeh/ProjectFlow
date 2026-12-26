package tn.essat.projectflow.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.auth.AuthResponse;
import tn.essat.projectflow.dto.auth.LoginRequest;
import tn.essat.projectflow.dto.auth.RegisterRequest;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.mapper.UserMapper;
import tn.essat.projectflow.repository.UserRepository;
import tn.essat.projectflow.security.AuthenticatedUser;
import tn.essat.projectflow.security.JwtService;

/** Inscription et connexion des utilisateurs. */
@Service
public class AuthService {

    private final UserAccountFactory accountFactory;
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public AuthService(UserAccountFactory accountFactory, UserRepository userRepository,
                       AuthenticationManager authenticationManager, JwtService jwtService, UserMapper userMapper) {
        this.accountFactory = accountFactory;
        this.userRepository = userRepository;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        return buildResponse(accountFactory.create(request.toNewAccount()));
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
