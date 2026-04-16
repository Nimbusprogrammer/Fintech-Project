package com.finance.ledger.consumer.repository;

import com.finance.ledger.consumer.entity.TransactionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<TransactionEntity, String>, JpaSpecificationExecutor<TransactionEntity> {
    Page<TransactionEntity> findByUserId(String userId, Pageable pageable);

    int countByUserIdAndCreatedAtBetween(String userId, Instant startTime, Instant endTime);

    List<TransactionEntity> findTop20ByUserIdAndStatusOrderByCreatedAtDesc(String userId, String status);
}
