package com.sentinelledger.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import com.sentinelledger.entity.CustomerInvitation;

public interface CustomerInvitationRepository extends JpaRepository<CustomerInvitation, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM CustomerInvitation i WHERE i.tokenHash = :tokenHash")
    Optional<CustomerInvitation> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM CustomerInvitation i WHERE i.account.id = :accountId AND i.used = false")
    Optional<CustomerInvitation> findByAccountIdAndUsedFalseForUpdate(@Param("accountId") Long accountId);

    boolean existsByAccountIdAndUsedFalse(Long accountId);
    Optional<CustomerInvitation> findByAccountIdAndUsedFalse(Long accountId);
}
