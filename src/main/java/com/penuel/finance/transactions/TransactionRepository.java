package com.penuel.finance.transactions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    /** Pass the same id twice: a transfer is listed in both of its accounts. */
    Page<Transaction> findByAccountIdOrToAccountIdOrderByDateDesc(Long accountId, Long toAccountId, Pageable pageable);

    @Query("""
        select t from Transaction t
        where (t.account.id = :accountId or t.toAccount.id = :accountId)
          and t.date between :from and :to
        order by t.date desc
        """)
    List<Transaction> findForAccountBetween(
            @Param("accountId") Long accountId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    Optional<Transaction> findByIdAndAccountUserId(Long id, Long userId);

    boolean existsByAccountIdOrToAccountId(Long accountId, Long toAccountId);

    boolean existsByCategoryId(Long categoryId);

    @Query("""
        select coalesce(sum(case
                   when t.transactionType = com.penuel.finance.transactions.TransactionType.INCOME
                     or t.toAccount.id = :accountId
                   then t.amount else -t.amount end), 0)
        from Transaction t
        where t.account.id = :accountId or t.toAccount.id = :accountId
        """)
    BigDecimal sumForAccount(@Param("accountId") Long accountId);

    /** The same sum for all of the user's accounts at once. Accounts without transactions are left out. */
    @Query("""
        select new com.penuel.finance.transactions.AccountTotal(a.id, sum(case
                   when t.transactionType = com.penuel.finance.transactions.TransactionType.INCOME
                     or t.toAccount.id = a.id
                   then t.amount else -t.amount end))
        from Transaction t join Account a on a.id = t.account.id or a.id = t.toAccount.id
        where a.user.id = :userId
        group by a.id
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

    @Modifying
    @Query("delete from Transaction x where x.account.id in (select a.id from Account a where a.user.id in :userIds)")
    void deleteForUsers(@Param("userIds") List<Long> userIds);
}
