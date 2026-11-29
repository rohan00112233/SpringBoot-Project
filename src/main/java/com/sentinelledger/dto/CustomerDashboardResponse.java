package com.sentinelledger.dto;

import java.math.BigDecimal;
import java.util.List;

public record CustomerDashboardResponse(
    Long accountId,
    String accountHolderName,
    String accountNumber,
    BigDecimal balance,
    List<TransactionResponse> transactions
) {}
