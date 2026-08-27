package com.platform.admin;

import com.platform.common.config.AppProperties;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserRepository;
import com.platform.users.UserStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Locale;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrap(
            AppProperties appProperties,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = appProperties.getAdmin().getBootstrapEmail();
        String password = appProperties.getAdmin().getBootstrapPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        var existing = userRepository.findByEmailIgnoreCase(normalized);
        if (existing.isPresent()) {
            log.warn(
                    "Bootstrap admin skipped: {} already exists as {}. Use a different ADMIN_BOOTSTRAP_EMAIL.",
                    normalized,
                    existing.get().getRole()
            );
            return;
        }
        User admin = new User();
        admin.setEmail(normalized);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setGdprConsentAt(Instant.now());
        userRepository.save(admin);
        log.info("Bootstrap admin created for {}", normalized);
    }
}
