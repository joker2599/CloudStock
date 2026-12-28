package com.cloudstock.auth.service;

import com.cloudstock.auth.domain.UserAccount;
import com.cloudstock.auth.dto.LoginRequest;
import com.cloudstock.auth.dto.LoginResponse;
import com.cloudstock.auth.exception.InvalidCredentialsException;
import com.cloudstock.auth.repository.UserAccountRepository;
import com.cloudstock.common.security.JwtSupport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final String jwtSecret;
    private final long expirationMs;

    public AuthService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${cloudstock.jwt.secret}") String jwtSecret,
            @Value("${cloudstock.jwt.expiration-ms}") long expirationMs
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtSecret = jwtSecret;
        this.expirationMs = expirationMs;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByUsername(request.username())
                .filter(UserAccount::isEnabled)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }

        String token = JwtSupport.generateToken(
                jwtSecret,
                user.getUsername(),
                user.getId(),
                List.of(user.getRole().name()),
                expirationMs
        );

        return new LoginResponse(token, "Bearer", expirationMs / 1000, user.getUsername(), user.getRole().name());
    }
}
