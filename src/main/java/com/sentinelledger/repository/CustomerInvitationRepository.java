package com.sentinelledger.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.sentinelledger.entity.CustomerInvitation;

public interface CustomerInvitationRepository extends JpaRepository<CustomerInvitation, Long> {
    Optional<CustomerInvitation> findByTokenHash(String tokenHash);
    boolean existsByAccountIdAndUsedFalse(Long accountId);
    Optional<CustomerInvitation> findByAccountIdAndUsedFalse(Long accountId);
}
