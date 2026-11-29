package com.sentinelledger.dto;

import java.math.BigDecimal;

public record CustomerAccountResponse(Long id, String accountHolderName, String accountNumber, BigDecimal balance) {}
