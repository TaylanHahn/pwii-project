package dev.nullbank.finance.service;

import dev.nullbank.finance.domain.Category;
import dev.nullbank.finance.domain.Transaction;
import dev.nullbank.finance.domain.User;
import dev.nullbank.finance.repository.CategoryRepository;
import dev.nullbank.finance.repository.TransactionRepository;
import dev.nullbank.finance.repository.UserRepository;
import dev.nullbank.finance.resource.ApiException;
import dev.nullbank.finance.resource.dto.FinanceDtos.SummaryResponse;
import dev.nullbank.finance.resource.dto.FinanceDtos.TransactionRequest;
import dev.nullbank.finance.resource.dto.FinanceDtos.TransactionResponse;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.util.List;

@ApplicationScoped
public class TransactionService {

    private static final Logger LOG = Logger.getLogger(TransactionService.class);

    @Inject
    TransactionRepository transactionRepository;

    @Inject
    CategoryRepository categoryRepository;

    @Inject
    UserRepository userRepository;

    @Inject
    MeterRegistry meterRegistry;

    public List<TransactionResponse> listByUser(Long userId) {
        return transactionRepository.listByUserId(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    /* Registra a movimentação validando antes se o tipo é válido e se a categoria informada pertence ao usuário autenticado */ 
    @Transactional
    public TransactionResponse create(Long userId, TransactionRequest request) {
        String normalizedType = validateType(request.type());

        User user = userRepository.findByIdOptional(userId)
                .orElseThrow(() -> new ApiException(404, "Usuário não encontrado."));

        Category category = categoryRepository.findByIdAndUserId(request.categoryId(), userId)
                .orElseThrow(() -> new ApiException(404, "Categoria informada não existe ou não pertence ao usuário."));

        Transaction tx = new Transaction(
                request.description().trim(),
                request.amount(),
                normalizedType,
                request.transactionDate(),
                category,
                user
        );
        transactionRepository.persist(tx);

        meterRegistry.counter("nullbank.finance.transactions.created", "type", normalizedType).increment();
        LOG.infof("Transação registrada: id=%d, tipo=%s, valor=%s, userId=%d",
                tx.getId(), normalizedType, tx.getAmount(), userId);

        return toResponse(tx);
    }

    @Transactional
    public TransactionResponse update(Long userId, Long transactionId, TransactionRequest request) {
        String normalizedType = validateType(request.type());

        Transaction tx = transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new ApiException(404, "Transação não encontrada."));

        Category category = categoryRepository.findByIdAndUserId(request.categoryId(), userId)
                .orElseThrow(() -> new ApiException(404, "Categoria informada não existe ou não pertence ao usuário."));

        tx.setDescription(request.description().trim());
        tx.setAmount(request.amount());
        tx.setType(normalizedType);
        tx.setTransactionDate(request.transactionDate());
        tx.setCategory(category);

        return toResponse(tx);
    }

    @Transactional
    public void delete(Long userId, Long transactionId) {
        Transaction tx = transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new ApiException(404, "Transação não encontrada."));
        transactionRepository.delete(tx);
    }

    // Soma todas as receitas e despesas do usuário para o relatorio
    public SummaryResponse getSummary(Long userId) {
        List<Transaction> transactions = transactionRepository.listByUserId(userId);

        BigDecimal totalIncome = transactions.stream()
                .filter(t -> "INCOME".equalsIgnoreCase(t.getType()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpense = transactions.stream()
                .filter(t -> "EXPENSE".equalsIgnoreCase(t.getType()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal balance = totalIncome.subtract(totalExpense);

        return new SummaryResponse(totalIncome, totalExpense, balance, transactions.size());
    }

    private String validateType(String type) {
        if (type == null) {
            throw new ApiException(400, "O tipo da transação deve ser INCOME ou EXPENSE.");
        }
        String upper = type.trim().toUpperCase();
        if (!upper.equals("INCOME") && !upper.equals("EXPENSE")) {
            throw new ApiException(400, "Tipo inválido. Use apenas INCOME (receita) ou EXPENSE (despesa).");
        }
        return upper;
    }

    private TransactionResponse toResponse(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getDescription(),
                tx.getAmount(),
                tx.getType(),
                tx.getTransactionDate(),
                tx.getCategory().getId(),
                tx.getCategory().getName()
        );
    }
}