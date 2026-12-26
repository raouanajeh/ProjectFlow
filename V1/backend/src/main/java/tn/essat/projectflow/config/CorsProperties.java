package tn.essat.projectflow.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Origines autorisées pour le frontend Angular (app.cors.*). */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
