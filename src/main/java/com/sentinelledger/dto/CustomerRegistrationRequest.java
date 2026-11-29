package com.sentinelledger.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRegistrationRequest(
    @NotBlank @Email @Size(max = 180) String email,
    @NotBlank @Size(min = 12, max = 72) String password,
    @NotBlank String invitationCode
) {}
