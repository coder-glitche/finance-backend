package com.finance.records.repository;

import com.finance.records.entity.Transaction;
import com.finance.records.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // Exclude soft-deleted records
    Optional<Transaction> findByIdAndDeletedFalse(Long id);

    /**
     * Flexible filtered query: all params are optional — pass null to skip a filter.
     */
    @Query("""
            SELECT t FROM Transaction t
            WHERE t.deleted = false
              AND (:type IS NULL OR t.type = :type)
              AND (:category IS NULL OR LOWER(t.category) LIKE LOWER(CONCAT('%', :category, '%')))
              AND (:startDate IS NULL OR t.date >= :startDate)
              AND (:endDate IS NULL OR t.date <= :endDate)
            ORDER BY t.date DESC, t.createdAt DESC
            """)
    Page<Transaction> findWithFilters(
            @Param("type") TransactionType type,
            @Param("category") String category,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );

    // Dashboard aggregates

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.deleted = false AND t.type = :type")
    BigDecimal sumByType(@Param("type") TransactionType type);

    @Query("""
            SELECT t.category, COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.deleted = false AND t.type = :type
            GROUP BY t.category
            ORDER BY SUM(t.amount) DESC
            """)
    List<Object[]> sumGroupedByCategoryAndType(@Param("type") TransactionType type);

    @Query("""
            SELECT FUNCTION('YEAR', t.date), FUNCTION('MONTH', t.date), t.type, COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.deleted = false
              AND t.date >= :since
            GROUP BY FUNCTION('YEAR', t.date), FUNCTION('MONTH', t.date), t.type
            ORDER BY FUNCTION('YEAR', t.date), FUNCTION('MONTH', t.date)
            """)
    List<Object[]> monthlyTrends(@Param("since") LocalDate since);

    @Query("""
            SELECT t FROM Transaction t
            WHERE t.deleted = false
            ORDER BY t.createdAt DESC
            """)
    Page<Transaction> findRecentActivity(Pageable pageable);
}
