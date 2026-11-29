package com.sentinelledger.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.sentinelledger.entity.FraudAlert;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {
    List<FraudAlert> findAllByOrderByCreatedAtDesc();
}
