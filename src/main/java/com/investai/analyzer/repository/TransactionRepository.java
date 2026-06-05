package com.investai.analyzer.repository;

import com.investai.analyzer.model.entity.Transaction;
import com.investai.analyzer.model.enums.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByBankAccountId(Long bankAccountId);

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.bankAccount.id = :accountId AND t.transactionType = :type")
    BigDecimal sumAmountByAccountIdAndType(@Param("accountId") Long accountId, @Param("type") TransactionType type);

    @Query("SELECT t.category, SUM(t.amount) FROM Transaction t WHERE t.bankAccount.userProfile.id = :userId AND t.transactionType = 'DEBIT' GROUP BY t.category")
    List<Object[]> sumExpensesByCategoryForUser(@Param("userId") Long userId);
}
