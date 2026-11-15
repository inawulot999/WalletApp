package com.inawulot.wallet.repository;

import com.inawulot.wallet.domain.SocialLoginCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.time.Instant;

public interface SocialLoginCodeRepository extends JpaRepository<SocialLoginCode, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SocialLoginCode> findByCodeHash(String codeHash);

    long deleteByExpiresAtBefore(Instant cutoff);
}
