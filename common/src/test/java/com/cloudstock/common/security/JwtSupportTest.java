package com.cloudstock.common.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtSupportTest {

    private static final String SECRET = "cloudstock-super-secret-key-32b!";

    @Test
    void generatesAndParsesToken() {
        String token = JwtSupport.generateToken(SECRET, "admin", 1L, List.of("ADMIN"), 60_000);

        Claims claims = JwtSupport.parse(SECRET, token);

        assertEquals("admin", claims.getSubject());
        assertEquals(1L, JwtSupport.userId(claims));
        assertEquals(List.of("ADMIN"), JwtSupport.roles(claims));
        assertTrue(JwtSupport.isValid(SECRET, token));
    }

    @Test
    void rejectsTamperedToken() {
        String token = JwtSupport.generateToken(SECRET, "user", 2L, List.of("USER"), 60_000);
        assertFalse(JwtSupport.isValid(SECRET, token + "x"));
    }
}
