package dev.nullbank.finance.repository;

import dev.nullbank.finance.domain.Category;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class CategoryRepository implements PanacheRepository<Category> {

    public List<Category> listByUserId(Long userId) {
        return list("user.id = ?1 ORDER BY name ASC", userId);
    }

    public Optional<Category> findByIdAndUserId(Long id, Long userId) {
        return find("id = ?1 AND user.id = ?2", id, userId).firstResultOptional();
    }
}