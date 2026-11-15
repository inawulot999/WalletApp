package com.inawulot.wallet.service;

import com.inawulot.wallet.domain.SocialLoginCode;
import com.inawulot.wallet.domain.SocialLoginIdentity;
import com.inawulot.wallet.domain.WalletUser;
import com.inawulot.wallet.exception.ComplianceException;
import com.inawulot.wallet.repository.SocialLoginCodeRepository;
import com.inawulot.wallet.repository.SocialLoginIdentityRepository;
import com.inawulot.wallet.repository.WalletUserRepository;
import com.inawulot.wallet.dto.AuthResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

@Service
public class SocialLoginService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String INVALID_LOGIN = "Social sign-in could not be completed. Please try again.";

    private final SocialLoginIdentityRepository identities;
    private final SocialLoginCodeRepository codes;
    private final WalletUserRepository users;
    private final PasswordEncoder passwords;
    private final HashingService hashing;
    private final UserService userService;

    public SocialLoginService(SocialLoginIdentityRepository identities, SocialLoginCodeRepository codes,
                              WalletUserRepository users, PasswordEncoder passwords, HashingService hashing,
                              UserService userService) {
        this.identities = identities;
        this.codes = codes;
        this.users = users;
        this.passwords = passwords;
        this.hashing = hashing;
        this.userService = userService;
    }

    @Transactional
    public String createLoginCode(String provider, OidcUser principal) {
        codes.deleteByExpiresAtBefore(Instant.now());
        String normalizedProvider = provider.toLowerCase(Locale.ROOT);
        String subject = principal.getSubject();
        if (!normalizedProvider.equals("google") && !normalizedProvider.equals("apple")) {
            throw new ComplianceException(INVALID_LOGIN);
        }

        WalletUser user = identities.findByProviderAndProviderSubject(normalizedProvider, subject)
                .map(identity -> users.findById(identity.getWalletUserId())
                        .orElseThrow(() -> new ComplianceException(INVALID_LOGIN)))
                .orElseGet(() -> createOrLinkAccount(normalizedProvider, subject, principal));

        byte[] randomCode = new byte[32];
        RANDOM.nextBytes(randomCode);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(randomCode);
        codes.save(new SocialLoginCode(hashing.sha256(code), user.getId(), Instant.now().plusSeconds(90)));
        return code;
    }

    @Transactional
    public AuthResponse exchangeLoginCode(String code) {
        if (code == null || !code.matches("[A-Za-z0-9_-]{40,48}")) {
            throw new ComplianceException(INVALID_LOGIN);
        }
        SocialLoginCode loginCode = codes.findByCodeHash(hashing.sha256(code))
                .orElseThrow(() -> new ComplianceException(INVALID_LOGIN));
        if (!loginCode.getExpiresAt().isAfter(Instant.now())) {
            codes.delete(loginCode);
            throw new ComplianceException(INVALID_LOGIN);
        }
        codes.delete(loginCode);
        WalletUser user = users.findById(loginCode.getWalletUserId())
                .orElseThrow(() -> new ComplianceException(INVALID_LOGIN));
        return userService.authResponseFor(user);
    }

    private WalletUser createOrLinkAccount(String provider, String subject, OidcUser principal) {
        String email = principal.getEmail();
        Object verifiedClaim = principal.getClaims().get("email_verified");
        if (email == null || email.isBlank() || !Boolean.parseBoolean(String.valueOf(verifiedClaim))) {
            throw new ComplianceException("A verified email address is required for social sign-in.");
        }
        final String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        WalletUser user = users.findByEmail(normalizedEmail).orElseGet(() -> {
            String name = principal.getFullName();
            if (name == null || name.isBlank()) name = normalizedEmail.substring(0, normalizedEmail.indexOf('@'));
            UUID userId = UUID.randomUUID();
            String randomSecret = UUID.randomUUID() + UUID.randomUUID().toString();
            String placeholderPhone = "S" + userId;
            WalletUser created = new WalletUser(userId, Instant.now(), name, normalizedEmail, placeholderPhone, "NG",
                    passwords.encode(randomSecret), hashing.sha256(UUID.randomUUID().toString()));
            return users.save(created);
        });
        identities.save(new SocialLoginIdentity(provider, subject, user.getId()));
        return user;
    }
}
