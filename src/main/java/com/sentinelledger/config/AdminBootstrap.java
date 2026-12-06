package com.sentinelledger.config;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.sentinelledger.entity.AppRole;
import com.sentinelledger.entity.AppUser;
import com.sentinelledger.repository.AppUserRepository;

@Configuration
public class AdminBootstrap {
    @Bean
    ApplicationRunner createInitialAdmin(AppUserRepository users, PasswordEncoder encoder,
            @Value("${APP_ADMIN_USERNAME:}") String username,
            @Value("${APP_ADMIN_PASSWORD:}") String password) {
        return args -> {
            if (username.isBlank() && password.isBlank()) return;
            if (username.isBlank() || password.length() < 12
                    || password.getBytes(StandardCharsets.UTF_8).length > 72)
                throw new IllegalStateException("Set both APP_ADMIN_USERNAME and an APP_ADMIN_PASSWORD between 12 and 72 UTF-8 bytes");
            String normalized=username.trim().toLowerCase(Locale.ROOT);
            var existing=users.findByUsernameIgnoreCase(normalized);
            if (existing.isPresent()) {
                if (existing.get().getRole()!=AppRole.ADMIN)
                    throw new IllegalStateException("Configured admin username is already assigned to a customer");
                return;
            }
            users.save(new AppUser(normalized, encoder.encode(password), AppRole.ADMIN, null));
        };
    }
}
