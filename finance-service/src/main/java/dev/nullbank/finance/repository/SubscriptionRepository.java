package dev.nullbank.finance.repository;

import dev.nullbank.finance.domain.Subscription;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;

@ApplicationScoped
public class SubscriptionRepository implements PanacheRepository<Subscription> {

    public Optional<Subscription> findByUserId(Long userId) {
        return find("user.id = ?1", userId).firstResultOptional();
    }
}