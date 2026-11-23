package dev.nullbank.analytics.resource.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record SubscriptionClientDto(
            Long id,
            Long userId,
            String planCode,
            String planName,
            boolean allowsAnalytics,
            String status
    ) {}

    public record SummaryClientDto(
            BigDecimal totalIncome,
            BigDecimal totalExpense,
            BigDecimal balance,
            int transactionCount
    ) {}

    public record TransactionClientDto(
            Long id,
            String description,
            BigDecimal amount,
            String type,
            LocalDate transactionDate,
            Long categoryId,
            String categoryName
    ) {}

    public record ReportSnapshotResponse(
            Long id,
            Long userId,
            BigDecimal totalIncome,
            BigDecimal totalExpense,
            BigDecimal balance,
            BigDecimal savingsRatePercent,
            String topExpenseCategory,
            String biggestExpenseDescription,
            BigDecimal biggestExpenseAmount,
            Map<String, BigDecimal> expensesByCategory,
            LocalDateTime generatedAt
    ) {}

    public record ErrorResponse(
            int status,
            String error,
            LocalDateTime timestamp
    ) {}
}