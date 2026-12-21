package com.markethub.security;

import com.markethub.security.domain.AppUser;
import com.markethub.security.domain.UserRole;
import com.markethub.security.repo.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;

@Configuration
public class AdminBootstrap {
    @Bean
    ApplicationRunner optionalAdminBootstrap(AppUserRepository users, PasswordEncoder encoder,
                                              @Value("${ADMIN_EMAIL:}") String email,
                                              @Value("${ADMIN_PASSWORD:}") String password) {
        return args -> {
            if (!StringUtils.hasText(email) && !StringUtils.hasText(password)) return;
            if (!StringUtils.hasText(email) || !StringUtils.hasText(password))
                throw new IllegalStateException("Для создания администратора задайте обе переменные ADMIN_EMAIL и ADMIN_PASSWORD");
            if (password.length() < 12 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
                throw new IllegalStateException("ADMIN_PASSWORD должен содержать от 12 до 72 UTF-8 байт");
            if (!users.existsByEmailIgnoreCase(email))
                users.save(new AppUser(email, "MarketHub Administrator", encoder.encode(password), UserRole.ADMIN));
        };
    }
}
