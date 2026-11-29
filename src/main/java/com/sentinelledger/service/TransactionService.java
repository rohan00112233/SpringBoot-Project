package com.sentinelledger.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sentinelledger.entity.Account;
import com.sentinelledger.entity.LedgerEntry;
import com.sentinelledger.entity.Transaction;
import com.sentinelledger.exception.ResourceNotFoundException;
import com.sentinelledger.repository.AccountRepository;
import com.sentinelledger.repository.LedgerEntryRepository;
import com.sentinelledger.repository.TransactionRepository;

@Service
public class TransactionService {
    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final FraudDetectionService fraudDetectionService;
    private final FraudAlertService fraudAlertService;

    public TransactionService(TransactionRepository transactionRepository, AccountRepository accountRepository,
            LedgerEntryRepository ledgerEntryRepository, FraudDetectionService fraudDetectionService,
            FraudAlertService fraudAlertService) {
        this.transactionRepository=transactionRepository;
        this.accountRepository=accountRepository;
        this.ledgerEntryRepository=ledgerEntryRepository;
        this.fraudDetectionService=fraudDetectionService;
        this.fraudAlertService=fraudAlertService;
    }

    @Transactional
    public Transaction createTransaction(Transaction transaction) {
        if (transaction.getAmount()==null || transaction.getAmount().compareTo(BigDecimal.ZERO)<=0)
            throw new IllegalArgumentException("Transaction amount must be greater than zero");
        Long senderId=transaction.getSenderAccountId(), receiverId=transaction.getReceiverAccountId();
        if (senderId==null || receiverId==null)
            throw new IllegalArgumentException("Sender and receiver account IDs are required");
        if (senderId.equals(receiverId))
            throw new IllegalArgumentException("Sender and receiver accounts must be different");

        if (fraudDetectionService.isHighValueTransaction(transaction.getAmount())) {
            String reason=fraudDetectionService.getFraudReason(transaction.getAmount());
            fraudAlertService.record(senderId, receiverId, transaction.getAmount(), reason);
            throw new IllegalArgumentException(reason + "; transaction was not processed");
        }

        Account first, second;
        if (senderId < receiverId) {
            first=accountRepository.findByIdForUpdate(senderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Sender account not found with id: "+senderId));
            second=accountRepository.findByIdForUpdate(receiverId)
                    .orElseThrow(() -> new ResourceNotFoundException("Receiver account not found with id: "+receiverId));
        } else {
            first=accountRepository.findByIdForUpdate(receiverId)
                    .orElseThrow(() -> new ResourceNotFoundException("Receiver account not found with id: "+receiverId));
            second=accountRepository.findByIdForUpdate(senderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Sender account not found with id: "+senderId));
        }

        Account sender=senderId.equals(first.getId())?first:second;
        Account receiver=receiverId.equals(first.getId())?first:second;
        if (sender.getBalance().compareTo(transaction.getAmount())<0)
            throw new IllegalArgumentException("Insufficient balance in sender account");

        sender.setBalance(sender.getBalance().subtract(transaction.getAmount()));
        receiver.setBalance(receiver.getBalance().add(transaction.getAmount()));
        accountRepository.save(sender);
        accountRepository.save(receiver);

        LocalDateTime now=LocalDateTime.now();
        transaction.setTransactionReference("TXN-"+UUID.randomUUID());
        transaction.setStatus("SUCCESS");
        transaction.setCreatedAt(now);
        Transaction saved=transactionRepository.save(transaction);

        LedgerEntry debit=new LedgerEntry();
        debit.setTransaction(saved); debit.setAccount(sender); debit.setEntryType("DEBIT");
        debit.setAmount(transaction.getAmount()); debit.setCreatedAt(now);
        ledgerEntryRepository.save(debit);

        LedgerEntry credit=new LedgerEntry();
        credit.setTransaction(saved); credit.setAccount(receiver); credit.setEntryType("CREDIT");
        credit.setAmount(transaction.getAmount()); credit.setCreatedAt(now);
        ledgerEntryRepository.save(credit);
        return saved;
    }

    public List<Transaction> getAllTransactions() { return transactionRepository.findAll(); }

    public Transaction getTransactionById(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with id: "+id));
    }

    public List<Transaction> getTransactionsByAccountId(Long accountId) {
        return transactionRepository.findBySenderAccountIdOrReceiverAccountId(accountId, accountId);
    }
}
