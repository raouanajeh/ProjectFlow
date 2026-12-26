package tn.essat.projectflow.service;

import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import tn.essat.projectflow.dto.user.NewAccount;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.exception.ConflictException;
import tn.essat.projectflow.repository.UserRepository;

/** Création des comptes : unicité de l'email, normalisation et hachage du mot de passe (une seule implémentation). */
@Component
public class UserAccountFactory {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserAccountFactory(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User create(NewAccount account) {
        String email = account.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Un compte existe déjà avec cet email");
        }
        User user = new User();
        user.setFirstName(account.firstName().trim());
        user.setLastName(account.lastName().trim());
        user.setEmail(email);
        user.setJobTitle(account.jobTitle());
        user.setRole(account.role());
        user.setPasswordHash(passwordEncoder.encode(account.password()));
        return userRepository.save(user);
    }
}
