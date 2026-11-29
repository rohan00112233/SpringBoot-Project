package com.sentinelledger.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sentinelledger.dto.*;
import com.sentinelledger.entity.*;
import com.sentinelledger.exception.ResourceNotFoundException;
import com.sentinelledger.repository.*;

@Service
public class AdminService {
    private final AccountRepository accounts;
    private final AppUserRepository users;
    private final CustomerInvitationRepository invitations;
    private final FraudAlertRepository alerts;
    private final SecureRandom random = new SecureRandom();

    public AdminService(AccountRepository accounts, AppUserRepository users,
            CustomerInvitationRepository invitations, FraudAlertRepository alerts) {
        this.accounts=accounts; this.users=users; this.invitations=invitations; this.alerts=alerts;
    }

    @Transactional
    public InvitationResponse invite(Long accountId) {
        Account account=accounts.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if (users.findAll().stream().anyMatch(u -> u.getAccount()!=null && u.getAccount().getId().equals(accountId)))
            throw new IllegalArgumentException("A customer login already exists for this account");
        String code=Base64.getUrlEncoder().withoutPadding().encodeToString(random.generateSeed(32));
        String hash=AuthService.hash(code);
        CustomerInvitation invitation=invitations.findByTokenHash(hash).orElse(null);
        if (invitations.existsByAccountIdAndUsedFalse(accountId))
            throw new IllegalArgumentException("An unused invitation already exists for this account");
        LocalDateTime expires=LocalDateTime.now().plusHours(24);
        invitations.save(new CustomerInvitation(hash, account, expires));
        return new InvitationResponse(accountId, account.getAccountNumber(), code, expires);
    }

    @Transactional(readOnly = true)
    public List<CustomerAccountResponse> customers() {
        return users.findAll().stream().filter(u -> u.getRole()==AppRole.CUSTOMER && u.getAccount()!=null)
                .map(u -> new CustomerAccountResponse(u.getAccount().getId(),
                        u.getAccount().getAccountHolderName(), u.getAccount().getAccountNumber(),
                        u.getAccount().getBalance())).toList();
    }

    public List<FraudAlertResponse> fraudAlerts() {
        return alerts.findAllByOrderByCreatedAtDesc().stream().map(FraudAlertResponse::from).toList();
    }

    @Transactional
    public void reviewAlert(Long id) {
        FraudAlert alert=alerts.findById(id).orElseThrow(() -> new ResourceNotFoundException("Fraud alert not found"));
        alert.markReviewed();
    }
}
