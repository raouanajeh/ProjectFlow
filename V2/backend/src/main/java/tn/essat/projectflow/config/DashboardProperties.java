package tn.essat.projectflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Paramètres du tableau de bord (app.dashboard.*), auparavant codés en dur.
 *
 * @param upcomingDays       horizon des échéances proches, en jours
 * @param upcomingLimit      nombre maximal d'échéances affichées
 * @param recentActivityLimit nombre d'activités récentes affichées
 */
@ConfigurationProperties(prefix = "app.dashboard")
public record DashboardProperties(
        @DefaultValue("7") int upcomingDays,
        @DefaultValue("5") int upcomingLimit,
        @DefaultValue("10") int recentActivityLimit) {
}
