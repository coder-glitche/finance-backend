package com.finance.records.config;

import com.finance.records.entity.Transaction;
import com.finance.records.enums.TransactionType;
import com.finance.records.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Seeds sample transactions so the dashboard APIs return meaningful data immediately.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final TransactionRepository repo;

    @Override
    public void run(String... args) {
        if (repo.count() == 0) {
            LocalDate now = LocalDate.now();

            repo.save(tx(new BigDecimal("5000.00"), TransactionType.INCOME, "Salary",
                    now.minusMonths(1).withDayOfMonth(1), "Monthly salary", 1L));
            repo.save(tx(new BigDecimal("1200.00"), TransactionType.EXPENSE, "Rent",
                    now.minusMonths(1).withDayOfMonth(5), "Monthly rent", 1L));
            repo.save(tx(new BigDecimal("350.50"), TransactionType.EXPENSE, "Groceries",
                    now.minusMonths(1).withDayOfMonth(10), null, 2L));
            repo.save(tx(new BigDecimal("200.00"), TransactionType.EXPENSE, "Utilities",
                    now.minusMonths(1).withDayOfMonth(15), "Electric + water", 1L));
            repo.save(tx(new BigDecimal("800.00"), TransactionType.INCOME, "Freelance",
                    now.minusMonths(1).withDayOfMonth(20), "Design project", 2L));
            repo.save(tx(new BigDecimal("5000.00"), TransactionType.INCOME, "Salary",
                    now.withDayOfMonth(1), "Monthly salary", 1L));
            repo.save(tx(new BigDecimal("1200.00"), TransactionType.EXPENSE, "Rent",
                    now.withDayOfMonth(5), "Monthly rent", 1L));
            repo.save(tx(new BigDecimal("420.75"), TransactionType.EXPENSE, "Groceries",
                    now.withDayOfMonth(8), null, 2L));
            repo.save(tx(new BigDecimal("95.00"), TransactionType.EXPENSE, "Transport",
                    now.withDayOfMonth(12), "Monthly pass", 2L));
            repo.save(tx(new BigDecimal("1500.00"), TransactionType.INCOME, "Freelance",
                    now.withDayOfMonth(15), "Development contract", 2L));

            log.info("Seeded 10 sample transactions");
        }
    }

    private Transaction tx(BigDecimal amount, TransactionType type, String category,
                           LocalDate date, String notes, Long userId) {
        return Transaction.builder()
                .amount(amount).type(type).category(category)
                .date(date).notes(notes).createdByUserId(userId).build();
    }
}
