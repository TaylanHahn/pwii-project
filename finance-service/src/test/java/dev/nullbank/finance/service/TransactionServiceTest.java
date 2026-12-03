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
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    TransactionRepository transactionRepository;

    @Mock
    CategoryRepository categoryRepository;

    @Mock
    UserRepository userRepository;

    SimpleMeterRegistry meterRegistry;
    TransactionService transactionService;

    @BeforeEach
    void setup() {
        meterRegistry = new SimpleMeterRegistry();
        transactionService = new TransactionService();
        transactionService.transactionRepository = transactionRepository;
        transactionService.categoryRepository = categoryRepository;
        transactionService.userRepository = userRepository;
        transactionService.meterRegistry = meterRegistry;
    }

    @Test
    void deveCriarTransacaoNormalizandoTipoEIncrementandoMetrica() {
        User user = new User("Taylan", "taylan@nullbank.dev", "hash");
        user.setId(1L);
        Category category = new Category("Salário", "Receitas", user);
        category.setId(2L);

        when(userRepository.findByIdOptional(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(category));
        doAnswer(invocation -> {
            Transaction tx = invocation.getArgument(0);
            tx.setId(100L);
            return null;
        }).when(transactionRepository).persist(any(Transaction.class));

        TransactionRequest request = new TransactionRequest(
                "Bolsa Estágio",
                new BigDecimal("2500.00"),
                "income",
                LocalDate.of(2026, 11, 1),
                2L
        );

        TransactionResponse response = transactionService.create(1L, request);

        assertEquals(100L, response.id());
        assertEquals("INCOME", response.type());
        assertEquals("Salário", response.categoryName());
        assertEquals(1.0, meterRegistry.counter("nullbank.finance.transactions.created", "type", "INCOME").count());
    }

    @Test
    void deveRejeitarTipoDeTransacaoInvalido() {
        TransactionRequest request = new TransactionRequest(
                "Teste",
                new BigDecimal("100.00"),
                "TRANSFER",
                LocalDate.of(2026, 11, 1),
                1L
        );

        ApiException ex = assertThrows(ApiException.class, () -> transactionService.create(1L, request));

        assertEquals(400, ex.getStatus());
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void deveCalcularResumoFinanceiroCorretamente() {
        User user = new User("Taylan", "taylan@nullbank.dev", "hash");
        Category salario = new Category("Salário", null, user);
        Category moradia = new Category("Moradia", null, user);

        List<Transaction> txs = List.of(
                new Transaction("Salário", new BigDecimal("4500.00"), "INCOME", LocalDate.of(2026, 11, 1), salario, user),
                new Transaction("Aluguel", new BigDecimal("1350.00"), "EXPENSE", LocalDate.of(2026, 11, 2), moradia, user),
                new Transaction("Luz", new BigDecimal("250.00"), "EXPENSE", LocalDate.of(2026, 11, 3), moradia, user)
        );
        when(transactionRepository.listByUserId(1L)).thenReturn(txs);

        SummaryResponse summary = transactionService.getSummary(1L);

        assertEquals(new BigDecimal("4500.00"), summary.totalIncome());
        assertEquals(new BigDecimal("1600.00"), summary.totalExpense());
        assertEquals(new BigDecimal("2900.00"), summary.balance());
        assertEquals(3, summary.transactionCount());
    }
}
