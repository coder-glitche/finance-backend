package com.finance.user.config;

import com.finance.user.entity.User;
import com.finance.user.enums.Role;
import com.finance.user.enums.UserStatus;
import com.finance.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the database with default users on every startup.
 * Useful for evaluation and testing — remove in production.
 *
 * Default credentials:
 *   admin   / admin123   (ADMIN)
 *   analyst / analyst123 (ANALYST)
 *   viewer  / viewer123  (VIEWER)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.save(User.builder()
                    .username("admin")
                    .email("admin@finance.com")
                    .passwordHash(passwordEncoder.encode("admin123"))
                    .role(Role.ADMIN)
                    .status(UserStatus.ACTIVE)
                    .build());

            userRepository.save(User.builder()
                    .username("analyst")
                    .email("analyst@finance.com")
                    .passwordHash(passwordEncoder.encode("analyst123"))
                    .role(Role.ANALYST)
                    .status(UserStatus.ACTIVE)
                    .build());

            userRepository.save(User.builder()
                    .username("viewer")
                    .email("viewer@finance.com")
                    .passwordHash(passwordEncoder.encode("viewer123"))
                    .role(Role.VIEWER)
                    .status(UserStatus.ACTIVE)
                    .build());

            log.info("Seeded default users: admin, analyst, viewer");
        }
    }
}
