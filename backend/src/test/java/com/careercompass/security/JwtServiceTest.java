package com.careercompass.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.careercompass.user.Role;
import com.careercompass.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String VALID_SECRET = "career-compass-test-secret-key-at-least-32-bytes";
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(VALID_SECRET, 3600000L);
        jwtService.init();
    }

    @Test
    void generateAndValidateToken_embedsUserIdEmailAndRole() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .userId(userId)
                .fullName("Aarav Kulkarni")
                .email("aarav@imcc.edu")
                .passwordHash("hashed")
                .role(Role.STUDENT)
                .active(true)
                .build();

        String token = jwtService.generateToken(user);
        Claims claims = jwtService.parseAndValidate(token);

        assertNotNull(token);
        assertEquals(userId, jwtService.extractUserId(claims));
        assertEquals("aarav@imcc.edu", claims.get("email", String.class));
        assertEquals("STUDENT", claims.get("role", String.class));
    }

    @Test
    void parseAndValidate_rejectsTamperedToken() {
        assertThrows(JwtException.class, () -> jwtService.parseAndValidate("invalid.jwt.token"));
    }

    @Test
    void init_rejectsShortSecret() {
        JwtService shortSecretService = new JwtService("too-short-secret", 3600000L);
        assertThrows(IllegalStateException.class, shortSecretService::init);
    }
}
