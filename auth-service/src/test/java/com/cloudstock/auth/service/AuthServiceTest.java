package com.cloudstock.auth.service;

import com.cloudstock.auth.domain.Role;
import com.cloudstock.auth.domain.UserAccount;
import com.cloudstock.auth.dto.LoginRequest;
import com.cloudstock.auth.dto.LoginResponse;
import com.cloudstock.auth.exception.InvalidCredentialsException;
import com.cloudstock.auth.repository.UserAccountRepository;
import com.cloudstock.common.security.JwtSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String SECRET = "cloudstock-super-secret-key-32b!";

    @Mock
    private UserAccountRepository userAccountRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userAccountRepository, passwordEncoder, SECRET, 3_600_000);
    }

    @Test
    void loginReturnsJwtWhenCredentialsAreValid() {
        UserAccount user = new UserAccount();
        user.setUsername("admin");
        user.setPassword(passwordEncoder.encode("Admin123!"));
        user.setRole(Role.ADMIN);
        user.setEnabled(true);
        when(userAccountRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        LoginResponse response = authService.login(new LoginRequest("admin", "Admin123!"));

        assertEquals("admin", response.username());
        assertEquals("ADMIN", response.role());
        assertEquals("Bearer", response.tokenType());
        assertTrue(JwtSupport.isValid(SECRET, response.token()));
    }

    @Test
    void loginFailsWhenPasswordIsWrong() {
        UserAccount user = new UserAccount();
        user.setUsername("admin");
        user.setPassword(passwordEncoder.encode("Admin123!"));
        user.setRole(Role.ADMIN);
        user.setEnabled(true);
        when(userAccountRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("admin", "bad-password")));
    }
}
