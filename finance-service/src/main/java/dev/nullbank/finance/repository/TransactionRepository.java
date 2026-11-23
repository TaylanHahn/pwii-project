package dev.nullbank.finance.repository;

import dev.nullbank.finance.domain.Transaction;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class TransactionRepository implements PanacheRepository<Transaction> {

    public List<Transaction> listByUserId(Long userId) {
        return list("user.id = ?1 ORDER BY transactionDate DESC, id DESC", userId);
    }

    public Optional<Transaction> findByIdAndUserId(Long id, Long userId) {
        return find("id = ?1 AND user.id = ?2", id, userId).firstResultOptional();
    }

    public long countByCategoryId(Long categoryId) {
        return count("category.id = ?1", categoryId);
    }
}