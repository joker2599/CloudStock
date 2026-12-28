package com.cloudstock.auth.config;

import com.cloudstock.auth.domain.Role;
import com.cloudstock.auth.domain.UserAccount;
import com.cloudstock.auth.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("!test")
public class DataInitializer {

    @Bean
    CommandLineRunner seedUsers(UserAccountRepository repository, PasswordEncoder passwordEncoder) {
        return args -> {
            createIfMissing(repository, passwordEncoder, "admin", "Admin123!", Role.ADMIN);
            createIfMissing(repository, passwordEncoder, "user", "User123!", Role.USER);
        };
    }

    private void createIfMissing(
            UserAccountRepository repository,
            PasswordEncoder passwordEncoder,
            String username,
            String rawPassword,
            Role role
    ) {
        if (repository.existsByUsername(username)) {
            return;
        }
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setEnabled(true);
        repository.save(user);
    }
}
