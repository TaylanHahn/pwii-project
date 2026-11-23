package dev.nullbank.finance.repository;

import dev.nullbank.finance.domain.Plan;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;

@ApplicationScoped
public class PlanRepository implements PanacheRepository<Plan> {

    public Optional<Plan> findByCode(String code) {
        return find("UPPER(code) = UPPER(?1)", code).firstResultOptional();
    }
}