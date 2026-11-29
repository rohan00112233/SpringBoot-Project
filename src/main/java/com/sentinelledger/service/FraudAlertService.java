package com.sentinelledger.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.sentinelledger.entity.FraudAlert;
import com.sentinelledger.repository.FraudAlertRepository;

@Service
public class FraudAlertService {
    private final FraudAlertRepository repository;
    public FraudAlertService(FraudAlertRepository repository) { this.repository = repository; }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long senderId, Long receiverId, java.math.BigDecimal amount, String reason) {
        repository.save(new FraudAlert(senderId, receiverId, amount, reason));
    }
}
