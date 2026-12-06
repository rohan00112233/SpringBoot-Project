package com.sentinelledger.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.sentinelledger.entity.AppUser;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByAccount_Id(Long accountId);
}
