package tn.essat.projectflow.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Paramètres de signature des jetons JWT (app.jwt.*).
 *
 * @param secret            clé HMAC encodée en Base64 (au moins 256 bits)
 * @param expirationMinutes durée de validité d'un jeton
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(@NotBlank String secret, @Positive long expirationMinutes) {
}
