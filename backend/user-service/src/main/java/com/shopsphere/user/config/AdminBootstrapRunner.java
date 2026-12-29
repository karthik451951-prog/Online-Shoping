package com.shopsphere.user.config;

import com.shopsphere.user.entity.Role;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Safely creates a default development ADMIN account if one does not already exist.
 * Password is always hashed with BCrypt. Override credentials via environment variables.
 */
@Configuration
@ConditionalOnProperty(name = "app.admin.bootstrap.enabled", havingValue = "true", matchIfMissing = true)
public class AdminBootstrapRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    @Bean
    CommandLineRunner bootstrapAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.full-name}") String fullName,
            @Value("${app.admin.email}") String email,
            @Value("${app.admin.password}") String password,
            @Value("${app.admin.phone}") String phone,
            @Value("${app.admin.address}") String address
    ) {
        return args -> {
            String normalizedEmail = email.trim().toLowerCase();
            if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                return;
            }
            User admin = new User();
            admin.setFullName(fullName);
            admin.setEmail(normalizedEmail);
            admin.setPassword(passwordEncoder.encode(password));
            admin.setPhone(phone);
            admin.setAddress(address);
            admin.setRole(Role.ADMIN);
            userRepository.save(admin);

            log.warn("Created default development ADMIN account for email='{}'. " +
                     "Change ADMIN_PASSWORD environment variable immediately in non-local environments!", normalizedEmail);
        };
    }
}
