package com.inawulot.wallet.repository;

import com.inawulot.wallet.domain.SocialLoginIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SocialLoginIdentityRepository extends JpaRepository<SocialLoginIdentity, UUID> {
    Optional<SocialLoginIdentity> findByProviderAndProviderSubject(String provider, String providerSubject);
}
