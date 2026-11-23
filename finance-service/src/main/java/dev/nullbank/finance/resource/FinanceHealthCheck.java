package dev.nullbank.finance.resource;

import dev.nullbank.finance.repository.PlanRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Liveness;
import org.eclipse.microprofile.health.Readiness;

@ApplicationScoped
public class FinanceHealthCheck {

    @Inject
    PlanRepository planRepository;

    @Produces
    @Liveness
    public HealthCheck liveness() {
        return () -> HealthCheckResponse.named("finance-service-liveness").up().build();
    }

    @Produces
    @Readiness
    public HealthCheck readiness() {
        return () -> {
            try {
                long plans = planRepository.count();
                return HealthCheckResponse.named("finance-db-readiness")
                        .status(plans >= 2)
                        .withData("registeredPlans", plans)
                        .build();
            } catch (Exception e) {
                return HealthCheckResponse.named("finance-db-readiness").down().build();
            }
        };
    }
}