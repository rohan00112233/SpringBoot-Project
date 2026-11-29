package com.sentinelledger.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CustomerTransferRequest(
    @NotBlank String receiverAccountNumber,
    @NotNull @DecimalMin("0.01") BigDecimal amount
) {}
