package com.inawulot.wallet;

import com.inawulot.wallet.domain.KycStatus;
import com.inawulot.wallet.domain.LedgerEntry;
import com.inawulot.wallet.domain.LedgerSide;
import com.inawulot.wallet.domain.MoneyAccount;
import com.inawulot.wallet.domain.WalletUser;
import com.inawulot.wallet.repository.LedgerEntryRepository;
import com.inawulot.wallet.repository.MoneyAccountRepository;
import com.inawulot.wallet.repository.WalletUserRepository;
import com.inawulot.wallet.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class WalletMoneyFlowSecurityTests {
    @Autowired WalletService walletService;
    @Autowired WalletUserRepository userRepository;
    @Autowired MoneyAccountRepository accountRepository;
    @Autowired LedgerEntryRepository ledgerRepository;

    @Test
    void rejectsZeroNegativeAndAbsurdAmountsBeforePosting() {
        UUID userId = verifiedUser();

        for (BigDecimal amount : List.of(BigDecimal.ZERO, new BigDecimal("-1"), new BigDecimal("1E100"))) {
            assertThatThrownBy(() -> walletService.fundUserWallet(userId, "NGN", amount, "test"))
                    .isInstanceOf(RuntimeException.class);
        }
        assertThat(walletService.getBalance(userId, "NGN")).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(walletService.getUserLedger(userId)).isEmpty();
    }

    @Test
    void concurrentDebitsNeverSpendMoreThanTheAvailableBalance() throws Exception {
        UUID userId = verifiedUser();
        walletService.fundUserWallet(userId, "NGN", new BigDecimal("10"), "concurrency fixture");

        int requests = 20;
        CountDownLatch ready = new CountDownLatch(requests);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(requests);
        try {
            List<Future<Boolean>> outcomes = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                outcomes.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        walletService.debitUserToSettlement(UUID.randomUUID(), userId, "NGN", BigDecimal.ONE, "race probe");
                        return true;
                    } catch (RuntimeException rejected) {
                        return false;
                    }
                }));
            }
            ready.await();
            start.countDown();
            long accepted = 0;
            for (Future<Boolean> outcome : outcomes) if (outcome.get()) accepted++;

            assertThat(accepted).isEqualTo(10);
            assertThat(walletService.getBalance(userId, "NGN")).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(walletService.getUserLedger(userId).stream()
                    .filter(entry -> entry.side() == LedgerSide.DEBIT && entry.accountReference().startsWith("USER:"))
                    .map(LedgerEntry::amount).reduce(BigDecimal.ZERO, BigDecimal::add))
                    .isEqualByComparingTo("10");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @Transactional
    void aRepeatedLedgerTransactionIdMustNotPostTwice() {
        UUID userId = verifiedUser();
        walletService.fundUserWallet(userId, "NGN", new BigDecimal("10"), "idempotency fixture");
        UUID transactionId = UUID.randomUUID();

        walletService.debitUserToSettlement(transactionId, userId, "NGN", BigDecimal.ONE, "first attempt");
        walletService.debitUserToSettlement(transactionId, userId, "NGN", BigDecimal.ONE, "retry");

        assertThat(walletService.getBalance(userId, "NGN")).isEqualByComparingTo("9");
        assertThat(ledgerRepository.findAll().stream().filter(entry -> transactionId.equals(entry.transactionId())))
                .hasSize(2);
    }

    private UUID verifiedUser() {
        UUID id = UUID.randomUUID();
        WalletUser user = new WalletUser(id, Instant.now(), "Money Flow Test", "test-" + id + "@example.test", "+2348012345678", "NG");
        user.approveKyc();
        userRepository.saveAndFlush(user);
        return id;
    }
}
