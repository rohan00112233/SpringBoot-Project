package com.sentinelledger.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.sentinelledger.entity.FraudAlert;

public record FraudAlertResponse(Long id, Long senderAccountId, Long receiverAccountId,
        BigDecimal amount, String reason, LocalDateTime createdAt, boolean reviewed) {
    public static FraudAlertResponse from(FraudAlert alert) {
        return new FraudAlertResponse(alert.getId(), alert.getSenderAccountId(),
                alert.getReceiverAccountId(), alert.getAmount(), alert.getReason(),
                alert.getCreatedAt(), alert.isReviewed());
    }
}
