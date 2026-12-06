package com.sentinelledger.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "customer_invitations")
public class CustomerInvitation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    private Account account;
    @Column(nullable = false)
    private LocalDateTime expiresAt;
    @Column(nullable = false)
    private boolean used;

    protected CustomerInvitation() {}
    public CustomerInvitation(String tokenHash, Account account, LocalDateTime expiresAt) {
        this.tokenHash=tokenHash; this.account=account; this.expiresAt=expiresAt; this.used=false;
    }
    public void renew(String tokenHash, LocalDateTime expiresAt) {
        this.tokenHash=tokenHash; this.expiresAt=expiresAt; this.used=false;
    }
    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public Account getAccount() { return account; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public boolean isUsed() { return used; }
    public void markUsed() { this.used=true; }
}
