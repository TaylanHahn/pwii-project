package dev.nullbank.finance.resource.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class FinanceDtos {

    private FinanceDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "O nome é obrigatório") String name,
            @NotBlank(message = "O e-mail é obrigatório") @Email(message = "Formato de e-mail inválido") String email,
            @NotBlank(message = "A senha é obrigatória") @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres") String password
    ) {}

    public record LoginRequest(
            @NotBlank(message = "O e-mail é obrigatório") String email,
            @NotBlank(message = "A senha é obrigatória") String password
    ) {}

    public record AuthResponse(
            String token,
            String type,
            Long userId,
            String email,
            String role
    ) {}

    public record UserProfileResponse(
            Long id,
            String name,
            String email,
            String role,
            String currentPlan,
            LocalDateTime createdAt
    ) {}

    public record CategoryRequest(
            @NotBlank(message = "O nome da categoria é obrigatório") String name,
            String description
    ) {}

    public record CategoryResponse(
            Long id,
            String name,
            String description
    ) {}

    public record TransactionRequest(
            @NotBlank(message = "A descrição é obrigatória") String description,
            @NotNull(message = "O valor é obrigatório") @Positive(message = "O valor deve ser maior que zero") BigDecimal amount,
            @NotBlank(message = "O tipo é obrigatório (INCOME ou EXPENSE)") String type,
            @NotNull(message = "A data da transação é obrigatória") LocalDate transactionDate,
            @NotNull(message = "O ID da categoria é obrigatório") Long categoryId
    ) {}

    public record TransactionResponse(
            Long id,
            String description,
            BigDecimal amount,
            String type,
            LocalDate transactionDate,
            Long categoryId,
            String categoryName
    ) {}

    public record SummaryResponse(
            BigDecimal totalIncome,
            BigDecimal totalExpense,
            BigDecimal balance,
            int transactionCount
    ) {}

    public record SubscriptionRequest(
            @NotBlank(message = "O código do plano é obrigatório (FREE ou PRO)") String planCode
    ) {}

    public record SubscriptionResponse(
            Long id,
            Long userId,
            String planCode,
            String planName,
            BigDecimal monthlyPrice,
            boolean allowsAnalytics,
            String status,
            LocalDateTime updatedAt
    ) {}

    public record ErrorResponse(
            int status,
            String error,
            LocalDateTime timestamp
    ) {}
}