package dev.nullbank.analytics.resource;

import dev.nullbank.analytics.domain.ReportSnapshot;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Liveness;
import org.eclipse.microprofile.health.Readiness;

@ApplicationScoped
public class AnalyticsHealthCheck {

    // Sonda de Liveness: indica que o serviço subiu e está ativo
    @Produces
    @Liveness
    public HealthCheck liveness() {
        return () -> HealthCheckResponse.named("analytics-service-liveness").up().build();
    }

    // Sonda de Readiness: testa a consulta ao analytics_db antes de marcar como pronto
    @Produces
    @Readiness
    public HealthCheck readiness() {
        return () -> {
            try {
                long count = ReportSnapshot.count();
                return HealthCheckResponse.named("analytics-db-readiness")
                        .up()
                        .withData("totalSnapshots", count)
                        .build();
            } catch (Exception e) {
                return HealthCheckResponse.named("analytics-db-readiness").down().build();
            }
        };
    }
}