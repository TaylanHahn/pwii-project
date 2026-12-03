package dev.nullbank.analytics.service;

import dev.nullbank.analytics.client.FinanceClient;
import dev.nullbank.analytics.domain.ReportSnapshot;
import dev.nullbank.analytics.resource.ApiException;
import dev.nullbank.analytics.resource.dto.AnalyticsDtos.*;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    FinanceClient financeClient;

    SimpleMeterRegistry meterRegistry;
    AnalyticsService analyticsService;

    @BeforeEach
    void setup() {
        meterRegistry = new SimpleMeterRegistry();
        analyticsService = spy(new AnalyticsService());
        analyticsService.financeClient = financeClient;
        analyticsService.meterRegistry = meterRegistry;
    }

    @Test
    void deveBloquearGeracaoDeRelatorioParaPlanoFree() {
        when(financeClient.getMySubscription()).thenReturn(
                new SubscriptionClientDto(1L, 10L, "FREE", "Plano Gratuito", false, "ACTIVE")
        );

        ApiException ex = assertThrows(ApiException.class, () -> analyticsService.generateReport(10L));

        assertEquals(403, ex.getStatus());
        verify(financeClient, never()).getSummary();
        verify(financeClient, never()).getTransactions();
        assertEquals(1.0, meterRegistry.counter("nullbank.analytics.reports.denied").count());
    }

    @Test
    void deveGerarRelatorioECalcularIndicadoresParaPlanoPro() {
        when(financeClient.getMySubscription()).thenReturn(
                new SubscriptionClientDto(1L, 10L, "PRO", "Plano Profissional PRO", true, "ACTIVE")
        );
        when(financeClient.getSummary()).thenReturn(
                new SummaryClientDto(new BigDecimal("4000.00"), new BigDecimal("1500.00"), new BigDecimal("2500.00"), 3)
        );
        when(financeClient.getTransactions()).thenReturn(List.of(
                new TransactionClientDto(1L, "Salário", new BigDecimal("4000.00"), "INCOME", LocalDate.of(2026, 11, 1), 1L, "Salario"),
                new TransactionClientDto(2L, "Aluguel", new BigDecimal("1100.00"), "EXPENSE", LocalDate.of(2026, 11, 2), 2L, "Moradia"),
                new TransactionClientDto(3L, "Mercado", new BigDecimal("400.00"), "EXPENSE", LocalDate.of(2026, 11, 3), 3L, "Alimentacao")
        ));
        doAnswer(invocation -> {
            ReportSnapshot snap = invocation.getArgument(0);
            snap.id = 42L;
            return null;
        }).when(analyticsService).persistSnapshot(any(ReportSnapshot.class));

        ReportSnapshotResponse report = analyticsService.generateReport(10L);

        assertEquals(42L, report.id());
        assertEquals(new BigDecimal("62.50"), report.savingsRatePercent());
        assertEquals("Moradia", report.topExpenseCategory());
        assertEquals("Aluguel", report.biggestExpenseDescription());
        assertEquals(new BigDecimal("1100.00"), report.biggestExpenseAmount());
        assertEquals(new BigDecimal("1100.00"), report.expensesByCategory().get("Moradia"));
        assertEquals(new BigDecimal("400.00"), report.expensesByCategory().get("Alimentacao"));
        assertEquals(1.0, meterRegistry.counter("nullbank.analytics.reports.generated").count());
    }

    @Test
    void deveRetornar503NoFallbackQuandoFinanceServiceFalhar() {
        ApiException ex = assertThrows(ApiException.class,
                () -> analyticsService.generateReportFallback(10L, new RuntimeException("Connection refused")));

        assertEquals(503, ex.getStatus());
        assertEquals(1.0, meterRegistry.counter("nullbank.analytics.reports.fallback").count());
    }

    @Test
    void deveListarHistoricoDeserializandoGastosPorCategoria() {
        ReportSnapshot saved = new ReportSnapshot();
        saved.id = 5L;
        saved.userId = 10L;
        saved.totalIncome = new BigDecimal("3000.00");
        saved.totalExpense = new BigDecimal("1000.00");
        saved.balance = new BigDecimal("2000.00");
        saved.savingsRatePercent = new BigDecimal("66.67");
        saved.topExpenseCategory = "Moradia";
        saved.biggestExpenseDescription = "Aluguel";
        saved.biggestExpenseAmount = new BigDecimal("1000.00");
        saved.expensesByCategory = "Moradia:1000.00";
        saved.generatedAt = LocalDateTime.of(2026, 11, 10, 12, 0);

        doReturn(List.of(saved)).when(analyticsService).findSnapshotsByUserId(10L);

        List<ReportSnapshotResponse> history = analyticsService.listHistory(10L);

        assertEquals(1, history.size());
        assertEquals(new BigDecimal("1000.00"), history.get(0).expensesByCategory().get("Moradia"));
    }
}
