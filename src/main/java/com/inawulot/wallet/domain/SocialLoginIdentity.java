package com.inawulot.wallet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "social_login_identities", uniqueConstraints = {
        @UniqueConstraint(name = "uk_social_provider_subject", columnNames = {"provider", "provider_subject"})
})
public class SocialLoginIdentity {
    @Id
    private UUID id;

    @Column(nullable = false, length = 16)
    private String provider;

    @Column(name = "provider_subject", nullable = false, length = 255)
    private String providerSubject;

    @Column(name = "wallet_user_id", nullable = false)
    private UUID walletUserId;

    @Column(nullable = false)
    private Instant createdAt;

    protected SocialLoginIdentity() { }

    public SocialLoginIdentity(String provider, String providerSubject, UUID walletUserId) {
        this.id = UUID.randomUUID();
        this.provider = provider;
        this.providerSubject = providerSubject;
        this.walletUserId = walletUserId;
        this.createdAt = Instant.now();
    }

    public String getProvider() { return provider; }
    public String getProviderSubject() { return providerSubject; }
    public UUID getWalletUserId() { return walletUserId; }
}
