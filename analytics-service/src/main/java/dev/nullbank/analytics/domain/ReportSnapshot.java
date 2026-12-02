package dev.nullbank.analytics.domain;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/* Entidade do analytics_db usando Active Record (PanacheEntityBase).
Os bancos são isolados, então o userId fica salvo só como referência numérica, sem FK para o finance_db */
@Entity
@Table(name = "report_snapshots")
public class ReportSnapshot extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "user_id", nullable = false)
    public Long userId; // Referencia externa ao usuário do Finance DB

    @Column(name = "total_income", nullable = false, precision = 15, scale = 2)
    public BigDecimal totalIncome;

    @Column(name = "total_expense", nullable = false, precision = 15, scale = 2)
    public BigDecimal totalExpense;

    @Column(nullable = false, precision = 15, scale = 2)
    public BigDecimal balance;

    @Column(name = "savings_rate_percent", nullable = false, precision = 6, scale = 2)
    public BigDecimal savingsRatePercent;

    @Column(name = "top_expense_category", length = 100)
    public String topExpenseCategory;

    @Column(name = "biggest_expense_description", length = 150)
    public String biggestExpenseDescription;

    @Column(name = "biggest_expense_amount", precision = 15, scale = 2)
    public BigDecimal biggestExpenseAmount;

    @Column(name = "expenses_by_category", columnDefinition = "TEXT")
    public String expensesByCategory;

    @Column(name = "generated_at", nullable = false)
    public LocalDateTime generatedAt = LocalDateTime.now();

    public static List<ReportSnapshot> listByUserId(Long userId) {
        return list("userId = ?1 ORDER BY generatedAt DESC", userId);
    }
}