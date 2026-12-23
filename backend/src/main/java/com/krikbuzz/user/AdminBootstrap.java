package com.krikbuzz.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Creates the admin from environment variables. Signup can never create one. */
@Component
class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserService users;
    private final String email;
    private final String password;

    AdminBootstrap(UserService users,
            @Value("${krikbuzz.admin.email}") String email,
            @Value("${krikbuzz.admin.password}") String password) {
        this.users = users;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            log.info("ADMIN_EMAIL or ADMIN_PASSWORD not set; no admin created");
            return;
        }
        var existing = users.findByEmail(email);
        if (existing.isEmpty()) {
            if (password.length() < 12) {
                throw new IllegalStateException("ADMIN_PASSWORD must be at least 12 characters");
            }
            users.create(email, password, "Admin", Role.ADMIN);
            log.info("Admin account created");
        } else if (existing.get().role() != Role.ADMIN) {
            // Never promote: someone may have signed up with the admin email before us.
            log.warn("ADMIN_EMAIL belongs to a non-admin account; it was left unchanged");
        }
    }
}
