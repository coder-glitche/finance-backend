package com.finance.records.service;

import com.finance.records.dto.DashboardSummary;
import com.finance.records.dto.MonthlyTrend;
import com.finance.records.dto.TransactionResponse;
import com.finance.records.entity.Transaction;
import com.finance.records.enums.TransactionType;
import com.finance.records.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final TransactionRepository transactionRepository;
    private final TransactionService transactionService;

    // ------------------------------------------------------------------
    // High-level summary (totals + recent activity)
    // ------------------------------------------------------------------

    public DashboardSummary getSummary() {
        BigDecimal totalIncome = transactionRepository.sumByType(TransactionType.INCOME);
        BigDecimal totalExpenses = transactionRepository.sumByType(TransactionType.EXPENSE);
        BigDecimal netBalance = totalIncome.subtract(totalExpenses);

        List<DashboardSummary.CategorySummary> incomeByCategory =
                toCategorySummaries(transactionRepository.sumGroupedByCategoryAndType(TransactionType.INCOME));
        List<DashboardSummary.CategorySummary> expensesByCategory =
                toCategorySummaries(transactionRepository.sumGroupedByCategoryAndType(TransactionType.EXPENSE));

        List<TransactionResponse> recent = transactionRepository
                .findRecentActivity(PageRequest.of(0, 10))
                .getContent()
                .stream()
                .map(transactionService::toResponse)
                .toList();

        return DashboardSummary.builder()
                .totalIncome(totalIncome)
                .totalExpenses(totalExpenses)
                .netBalance(netBalance)
                .incomeByCategory(incomeByCategory)
                .expensesByCategory(expensesByCategory)
                .recentTransactions(recent)
                .build();
    }

    // ------------------------------------------------------------------
    // Monthly trends (last N months)
    // ------------------------------------------------------------------

    public List<MonthlyTrend> getMonthlyTrends(int months) {
        LocalDate since = LocalDate.now().minusMonths(months).withDayOfMonth(1);
        List<Object[]> rows = transactionRepository.monthlyTrends(since);

        // Merge INCOME and EXPENSE rows for the same (year, month) into a single MonthlyTrend
        Map<String, MonthlyTrend> map = new HashMap<>();
        for (Object[] row : rows) {
            int year = ((Number) row[0]).intValue();
            int month = ((Number) row[1]).intValue();
            TransactionType type = TransactionType.valueOf(row[2].toString());
            BigDecimal amount = (BigDecimal) row[3];

            String key = year + "-" + month;
            map.computeIfAbsent(key, k -> MonthlyTrend.builder()
                    .year(year).month(month)
                    .income(BigDecimal.ZERO).expenses(BigDecimal.ZERO).net(BigDecimal.ZERO)
                    .build());

            MonthlyTrend trend = map.get(key);
            if (type == TransactionType.INCOME) {
                trend.setIncome(amount);
            } else {
                trend.setExpenses(amount);
            }
            trend.setNet(trend.getIncome().subtract(trend.getExpenses()));
        }

        return map.values().stream()
                .sorted((a, b) -> {
                    int yearCmp = Integer.compare(a.getYear(), b.getYear());
                    return yearCmp != 0 ? yearCmp : Integer.compare(a.getMonth(), b.getMonth());
                })
                .toList();
    }

    // ------------------------------------------------------------------
    // Category breakdown
    // ------------------------------------------------------------------

    public Map<String, List<DashboardSummary.CategorySummary>> getCategoryBreakdown() {
        return Map.of(
                "income", toCategorySummaries(
                        transactionRepository.sumGroupedByCategoryAndType(TransactionType.INCOME)),
                "expenses", toCategorySummaries(
                        transactionRepository.sumGroupedByCategoryAndType(TransactionType.EXPENSE))
        );
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private List<DashboardSummary.CategorySummary> toCategorySummaries(List<Object[]> rows) {
        List<DashboardSummary.CategorySummary> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(DashboardSummary.CategorySummary.builder()
                    .category((String) row[0])
                    .total((BigDecimal) row[1])
                    .build());
        }
        return result;
    }
}
