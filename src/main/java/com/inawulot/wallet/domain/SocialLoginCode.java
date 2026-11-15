package com.inawulot.wallet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "social_login_codes")
public class SocialLoginCode {
    @Id
    @Column(length = 64)
    private String codeHash;

    @Column(nullable = false)
    private UUID walletUserId;

    @Column(nullable = false)
    private Instant expiresAt;

    protected SocialLoginCode() { }

    public SocialLoginCode(String codeHash, UUID walletUserId, Instant expiresAt) {
        this.codeHash = codeHash;
        this.walletUserId = walletUserId;
        this.expiresAt = expiresAt;
    }

    public UUID getWalletUserId() { return walletUserId; }
    public Instant getExpiresAt() { return expiresAt; }
}
