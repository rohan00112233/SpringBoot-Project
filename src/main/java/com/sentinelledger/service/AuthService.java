package com.sentinelledger.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;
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
        String email = request.email().trim().toLowerCase();
        if (users.existsByUsernameIgnoreCase(email)) throw new IllegalArgumentException("An account already exists for this email");
        CustomerInvitation invite = invitations.findByTokenHash(hash(request.invitationCode().trim()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid activation code"));
        if (invite.isUsed() || invite.getExpiresAt().isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Activation code is expired or already used");
        Account account = accounts.findById(invite.getAccount().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Linked bank account not found"));
        if (users.findAll().stream().anyMatch(u -> u.getAccount() != null && u.getAccount().getId().equals(account.getId())))
            throw new IllegalArgumentException("This bank account is already registered");
        users.save(new AppUser(email, encoder.encode(request.password()), AppRole.CUSTOMER, account));
        invite.markUsed();
        return "Customer registration successful";
    }

    public static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) { throw new IllegalStateException("Unable to process activation code", ex); }
    }
}
