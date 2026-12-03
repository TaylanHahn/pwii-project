package dev.nullbank.analytics.service;

import dev.nullbank.analytics.client.FinanceClient;
import dev.nullbank.analytics.domain.ReportSnapshot;
import dev.nullbank.analytics.resource.ApiException;
import dev.nullbank.analytics.resource.dto.AnalyticsDtos.*;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class AnalyticsService {

    private static final Logger LOG = Logger.getLogger(AnalyticsService.class);

    @Inject
    @RestClient
    FinanceClient financeClient;

    @Inject
    MeterRegistry meterRegistry;

    /* Orquestra a geração do relatório com tolerância a falhas: Timeout limita a espera, Retry tenta novamente e CircuitBreaker evita sobrecarregar o finance-service se ele cair. */
    @Transactional
    @Timeout(2500)
    @Retry(maxRetries = 2, delay = 300, abortOn = ApiException.class)
    @CircuitBreaker(requestVolumeThreshold = 4, failureRatio = 0.5, delay = 10000, skipOn = ApiException.class)
    @Fallback(fallbackMethod = "generateReportFallback", skipOn = ApiException.class)
    public ReportSnapshotResponse generateReport(Long userId) {
        LOG.infof("Iniciando geração de relatório analítico para userId=%d", userId);

        // Etapa 1 - Valida assinatura no Finance Service
        SubscriptionClientDto subscription = financeClient.getMySubscription();
        if (subscription == null || !"PRO".equalsIgnoreCase(subscription.planCode())) {
            meterRegistry.counter("nullbank.analytics.reports.denied").increment();
            LOG.warnf("Acesso negado ao relatório para userId=%d (Plano atual: %s)",
                    userId, subscription != null ? subscription.planCode() : "INDEFINIDO");
            throw new ApiException(403, "Acesso negado: o serviço de relatórios financeiros é exclusivo para assinantes do plano PRO.");
        }

        // Etapa 2 - Pega o resumo de caixa e lista de transações do Finance Service
        SummaryClientDto summary = financeClient.getSummary();
        List<TransactionClientDto> transactions = financeClient.getTransactions();

        // Etapa 3 - Processa os cálculos (gasto por categoria, maior despesa e taxa de poupança)
        Map<String, BigDecimal> expensesByCategory = transactions.stream()
                .filter(t -> "EXPENSE".equalsIgnoreCase(t.type()))
                .collect(Collectors.groupingBy(
                        TransactionClientDto::categoryName,
                        LinkedHashMap::new,
                        Collectors.reducing(BigDecimal.ZERO, TransactionClientDto::amount, BigDecimal::add)
                ));

        String topExpenseCategory = expensesByCategory.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("Nenhuma despesa registrada");

        TransactionClientDto biggestExpense = transactions.stream()
                .filter(t -> "EXPENSE".equalsIgnoreCase(t.type()))
                .max(Comparator.comparing(TransactionClientDto::amount))
                .orElse(null);

        BigDecimal savingsRate = BigDecimal.ZERO;
        if (summary.totalIncome() != null && summary.totalIncome().compareTo(BigDecimal.ZERO) > 0) {
            savingsRate = summary.balance()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(summary.totalIncome(), 2, RoundingMode.HALF_UP);
        }

        // Etapa 4 - Salva o histórico no Analytics DB
        ReportSnapshot snapshot = new ReportSnapshot();
        snapshot.userId = userId;
        snapshot.totalIncome = summary.totalIncome();
        snapshot.totalExpense = summary.totalExpense();
        snapshot.balance = summary.balance();
        snapshot.savingsRatePercent = savingsRate;
        snapshot.topExpenseCategory = topExpenseCategory;
        snapshot.biggestExpenseDescription = biggestExpense != null ? biggestExpense.description() : "N/A";
        snapshot.biggestExpenseAmount = biggestExpense != null ? biggestExpense.amount() : BigDecimal.ZERO;
        snapshot.expensesByCategory = serializeCategoryMap(expensesByCategory);
        snapshot.generatedAt = LocalDateTime.now();
        persistSnapshot(snapshot);

        meterRegistry.counter("nullbank.analytics.reports.generated").increment();
        LOG.infof("Relatório gerado e salvo com sucesso: snapshotId=%d, userId=%d", snapshot.id, userId);

        return toResponse(snapshot, expensesByCategory);
    }

    // Método de fallback chamado pelo SmallRye Fault Tolerance quando o finance-service está fora
    // ou estoura o timeout, devolvendo 503 com uma mensagem amigável em vez de quebrar a requisição
    public ReportSnapshotResponse generateReportFallback(Long userId, Throwable cause) {
        meterRegistry.counter("nullbank.analytics.reports.fallback").increment();
        LOG.errorf("Fallback acionado para userId=%d devido a falha na comunicação com o Finance Service: %s",
                userId, cause.getMessage());
        throw new ApiException(503,
                "O Serviço Financeiro está temporariamente indisponível ou demorou a responder. Tente gerar seu relatório novamente em instantes.");
    }

    public List<ReportSnapshotResponse> listHistory(Long userId) {
        return findSnapshotsByUserId(userId).stream()
                .map(s -> toResponse(s, deserializeCategoryMap(s.expensesByCategory)))
                .toList();
    }

    protected void persistSnapshot(ReportSnapshot snapshot) {
        snapshot.persist();
    }

    protected List<ReportSnapshot> findSnapshotsByUserId(Long userId) {
        return ReportSnapshot.listByUserId(userId);
    }

    private ReportSnapshotResponse toResponse(ReportSnapshot s, Map<String, BigDecimal> categoryMap) {
        return new ReportSnapshotResponse(
                s.id,
                s.userId,
                s.totalIncome,
                s.totalExpense,
                s.balance,
                s.savingsRatePercent,
                s.topExpenseCategory,
                s.biggestExpenseDescription,
                s.biggestExpenseAmount,
                categoryMap,
                s.generatedAt
        );
    }

    private String serializeCategoryMap(Map<String, BigDecimal> map) {
        if (map == null || map.isEmpty()) {
            return "";
        }
        return map.entrySet().stream()
                .map(e -> e.getKey() + ":" + e.getValue().toPlainString())
                .collect(Collectors.joining(";"));
    }

    private Map<String, BigDecimal> deserializeCategoryMap(String raw) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return map;
        }
        for (String pair : raw.split(";")) {
            String[] parts = pair.split(":");
            if (parts.length == 2) {
                map.put(parts[0], new BigDecimal(parts[1]));
            }
        }
        return map;
    }
}