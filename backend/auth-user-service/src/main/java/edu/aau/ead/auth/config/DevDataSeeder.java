package edu.aau.ead.auth.config;

import edu.aau.ead.auth.entity.Role;
import edu.aau.ead.auth.entity.User;
import edu.aau.ead.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${SEED_USER_PASSWORD:}")
    private String seedPassword;

    @Override
    public void run(String... args) {
        if (seedPassword == null || seedPassword.isBlank()) {
            log.info("Skipping dev user seeding (SEED_USER_PASSWORD not set)");
            return;
        }
        seed("admin@emergency.local", "System", "Admin", Role.ADMIN);
        seed("dispatcher@emergency.local", "Abebe", "Dispatcher", Role.DISPATCHER);
        seed("responder@emergency.local", "Sara", "Responder", Role.RESPONDER);
    }

    private void seed(String email, String firstName, String lastName, Role role) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        userRepository.save(User.builder()
                .email(email)
                .firstName(firstName)
                .lastName(lastName)
                .passwordHash(passwordEncoder.encode(seedPassword))
                .role(role)
                .enabled(true)
                .build());
        log.info("Seeded dev user {} with role {}", email, role);
    }
}