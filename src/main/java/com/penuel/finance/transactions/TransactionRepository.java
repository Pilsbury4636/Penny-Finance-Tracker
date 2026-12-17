package com.penuel.finance.transactions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Page<Transaction> findByAccountIdOrderByDateDesc(Long accountId, Pageable pageable);

    List<Transaction> findByAccountIdAndDateBetweenOrderByDateDesc(
            Long accountId, LocalDate from, LocalDate to);

    Optional<Transaction> findByIdAndAccountUserId(Long id, Long userId);

    boolean existsByAccountId(Long accountId);

    boolean existsByCategoryId(Long categoryId);

    @Query("""
        select coalesce(sum(case
                   when t.transactionType = com.penuel.finance.transactions.TransactionType.INCOME
                   then t.amount else -t.amount end), 0)
        from Transaction t
        where t.account.id = :accountId
        """)
    BigDecimal sumForAccount(@Param("accountId") Long accountId);
}