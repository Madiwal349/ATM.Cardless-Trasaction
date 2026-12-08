package com.example.faceatm.repository;

import com.example.faceatm.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByAccountIdOrderByTransactionTimeDesc(Long accountId);
}
