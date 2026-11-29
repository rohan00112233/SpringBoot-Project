package com.sentinelledger.service;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sentinelledger.dto.*;
import com.sentinelledger.entity.*;
import com.sentinelledger.exception.ResourceNotFoundException;
import com.sentinelledger.repository.*;

@Service
public class CustomerService {
    private final AppUserRepository users;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final TransactionService transactionService;

    public CustomerService(AppUserRepository users, AccountRepository accounts,
            TransactionRepository transactions, TransactionService transactionService) {
        this.users=users; this.accounts=accounts; this.transactions=transactions; this.transactionService=transactionService;
    }

    @Transactional(readOnly = true)
    public CustomerDashboardResponse dashboard(String username) {
        AppUser user = customer(username);
        Account account = user.getAccount();
        List<TransactionResponse> history = transactions
                .findBySenderAccountIdOrReceiverAccountId(account.getId(), account.getId())
                .stream().map(t -> new TransactionResponse(t.getId(), t.getTransactionReference(),
                        t.getSenderAccountId(), t.getReceiverAccountId(), t.getAmount(),
                        t.getTransactionType(), t.getStatus(), t.getCreatedAt())).toList();
        return new CustomerDashboardResponse(account.getId(), account.getAccountHolderName(),
                account.getAccountNumber(), account.getBalance(), history);
    }

    @Transactional
    public TransactionResponse transfer(String username, CustomerTransferRequest request) {
        AppUser user = customer(username);
        Account sender = user.getAccount();
        Account receiver = accounts.findByAccountNumber(request.receiverAccountNumber().trim())
                .orElseThrow(() -> new IllegalArgumentException("Receiver account could not be found"));
        if (sender.getId().equals(receiver.getId())) throw new IllegalArgumentException("You cannot transfer to your own account");
        Transaction transfer = new Transaction();
        transfer.setSenderAccountId(sender.getId());
        transfer.setReceiverAccountId(receiver.getId());
        transfer.setAmount(request.amount());
        transfer.setTransactionType("TRANSFER");
        Transaction saved = transactionService.createTransaction(transfer);
        return new TransactionResponse(saved.getId(), saved.getTransactionReference(),
                saved.getSenderAccountId(), saved.getReceiverAccountId(), saved.getAmount(),
                saved.getTransactionType(), saved.getStatus(), saved.getCreatedAt());
    }

    private AppUser customer(String username) {
        AppUser user = users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        if (user.getRole() != AppRole.CUSTOMER || user.getAccount() == null)
            throw new IllegalArgumentException("Customer account is not configured");
        return user;
    }
}
