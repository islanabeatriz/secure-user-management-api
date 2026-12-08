package com.islanacarvalho.userhub.infrastructure.config;

import com.islanacarvalho.userhub.business.UserService;
import com.islanacarvalho.userhub.infrastructure.entities.Role;
import com.islanacarvalho.userhub.infrastructure.repository.UserRepository;
import com.islanacarvalho.userhub.infrastructure.util.Emails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first ADMIN account from app.admin.email / app.admin.password
 * (ADMIN_EMAIL / ADMIN_PASSWORD) when it does not exist yet. Public
 * registration always creates regular users, so this is the only way to get an admin.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final UserService userService;

    @Value("${app.admin.email:}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            return;
        }
        String email = Emails.normalize(adminEmail);
        if (userRepository.existsByEmail(email)) {
            return;
        }
        userService.create(email, adminPassword, "Administrator", Role.ADMIN);
        log.info("Admin account created for {}", email);
    }
}
