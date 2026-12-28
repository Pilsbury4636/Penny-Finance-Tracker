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

    /** The same sum for all of the user's accounts at once. Accounts without transactions are left out. */
    @Query("""
        select new com.penuel.finance.transactions.AccountTotal(t.account.id, sum(case
                   when t.transactionType = com.penuel.finance.transactions.TransactionType.INCOME
                   then t.amount else -t.amount end))
        from Transaction t
        where t.account.user.id = :userId
        group by t.account.id
        """)
    List<AccountTotal> sumPerAccount(@Param("userId") Long userId);

    /** Adds up the user's expenses per category, over all accounts, biggest first. */
    @Query("""
        select new com.penuel.finance.transactions.CategorySpending(c.id, c.name, sum(t.amount))
        from Transaction t left join t.category c
        where t.account.user.id = :userId
          and t.transactionType = com.penuel.finance.transactions.TransactionType.EXPENSE
          and t.date between :from and :to
        group by c.id, c.name
        order by sum(t.amount) desc, c.name
        """)
    List<CategorySpending> sumExpensesByCategory(
            @Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}