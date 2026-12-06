package com.sentinelledger.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sentinelledger.dto.CustomerRegistrationRequest;
import com.sentinelledger.entity.*;
import com.sentinelledger.exception.ResourceNotFoundException;
import com.sentinelledger.repository.*;

@Service
public class AuthService {
    private final AppUserRepository users;
    private final CustomerInvitationRepository invitations;
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;

    public AuthService(AppUserRepository users, CustomerInvitationRepository invitations,
            AccountRepository accounts, PasswordEncoder encoder) {
        this.users = users; this.invitations = invitations; this.accounts = accounts; this.encoder = encoder;
    }

    @Transactional
    public String register(CustomerRegistrationRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Password must not exceed 72 UTF-8 bytes");

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByUsernameIgnoreCase(email))
            throw new IllegalArgumentException("An account already exists for this email");

        CustomerInvitation invite = invitations.findByTokenHashForUpdate(hash(request.invitationCode().trim()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid activation code"));
        if (invite.isUsed() || !invite.getExpiresAt().isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Activation code is expired or already used");

        Long accountId = invite.getAccount().getId();
        Account account = accounts.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Linked bank account not found"));
        if (users.existsByAccount_Id(accountId))
            throw new IllegalArgumentException("This bank account is already registered");

        users.save(new AppUser(email, encoder.encode(request.password()), AppRole.CUSTOMER, account));
        invite.markUsed();
        return "Customer registration successful";
    }

    public static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to process activation code", ex);
        }
    }
}
