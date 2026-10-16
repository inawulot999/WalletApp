package com.inawulot.wallet.repository;

import com.inawulot.wallet.domain.MoneyAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Collection;
import java.util.List;

public interface MoneyAccountRepository extends JpaRepository<MoneyAccount, String> {
    List<MoneyAccount> findByOwnerReferenceOrderByCurrencyAsc(String ownerReference);

    List<MoneyAccount> findByReferenceIn(Collection<String> references);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from MoneyAccount account where account.reference in :references order by account.reference")
    List<MoneyAccount> lockByReferences(@Param("references") Collection<String> references);
}
