package tn.essat.projectflow.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tn.essat.projectflow.config.JwtProperties;
import tn.essat.projectflow.entity.Role;

class JwtServiceTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQta2V5LWZvci1wcm9qZWN0Zmxvdy11bml0LXRlc3RzLTI1Ni1iaXRz";
    private static final String OTHER_SECRET = "YW5vdGhlci1zZWNyZXQta2V5LWZvci1wcm9qZWN0Zmxvdy10ZXN0cy0yNTYtYml0cw==";

    private final AuthenticatedUser user = new AuthenticatedUser(7L, "sana@test.tn", "hash", Role.PROJECT_MANAGER, true);

    @Test
    void generatedTokenIsValidAndCarriesSubject() {
        JwtService service = new JwtService(new JwtProperties(SECRET, 60));
        String token = service.generateToken(user);
        assertThat(service.extractValidSubject(token)).contains("sana@test.tn");
        assertThat(service.getExpirationSeconds()).isEqualTo(3600);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = new JwtService(new JwtProperties(OTHER_SECRET, 60)).generateToken(user);
        assertThat(new JwtService(new JwtProperties(SECRET, 60)).extractValidSubject(token)).isEmpty();
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService service = new JwtService(new JwtProperties(SECRET, 60));
        String token = service.generateToken(user);
        String tampered = token.substring(0, token.length() - 3) + "abc";
        assertThat(service.extractValidSubject(tampered)).isEmpty();
        assertThat(service.extractValidSubject("pas-un-jwt")).isEmpty();
    }

    @Test
    void authoritiesFollowRole() {
        assertThat(user.getAuthorities()).extracting("authority").containsExactly("ROLE_PROJECT_MANAGER");
        assertThat(user.isEnabled()).isTrue();
    }
}
