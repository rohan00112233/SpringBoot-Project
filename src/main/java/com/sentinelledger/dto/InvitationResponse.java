package com.sentinelledger.dto;

import java.time.LocalDateTime;

public record InvitationResponse(Long accountId, String accountNumber, String activationCode, LocalDateTime expiresAt) {}
