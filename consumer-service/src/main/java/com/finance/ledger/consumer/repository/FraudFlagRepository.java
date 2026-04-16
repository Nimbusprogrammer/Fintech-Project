package com.finance.ledger.consumer.repository;

import com.finance.ledger.consumer.entity.FraudFlagEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FraudFlagRepository extends JpaRepository<FraudFlagEntity, Long> {
    Page<FraudFlagEntity> findByUserId(String userId, Pageable pageable);
}
