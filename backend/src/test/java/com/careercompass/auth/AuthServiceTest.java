package com.careercompass.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.careercompass.auth.dto.AuthResponse;
import com.careercompass.auth.dto.RegisterRequest;
import com.careercompass.auth.dto.UserResponse;
import com.careercompass.common.exception.DuplicateResourceException;
import com.careercompass.security.CustomUserDetails;
import com.careercompass.security.JwtService;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_forcesStudentRoleAndReturnsJwt() {
        RegisterRequest request = new RegisterRequest("Aarav", "Aarav@IMCC.edu", "Password123!", "PRN001");
        UUID id = UUID.randomUUID();
        User saved = User.builder()
                .userId(id)
                .fullName("Aarav")
                .email("aarav@imcc.edu")
                .passwordHash("encoded-hash")
                .role(Role.STUDENT)
                .prnRollNo("PRN001")
                .active(true)
                .createdAt(Instant.now())
                .build();

        when(userRepository.existsByEmailIgnoreCase("aarav@imcc.edu")).thenReturn(false);
        when(userRepository.existsByPrnRollNo("PRN001")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("encoded-hash");
        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(jwtService.generateToken(saved)).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.register(request);

        assertEquals("jwt-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(Role.STUDENT, response.user().role());
        assertEquals("aarav@imcc.edu", response.user().email());
    }

    @Test
    void register_throwsConflictWhenEmailExists() {
        RegisterRequest request = new RegisterRequest("Aarav", "aarav@imcc.edu", "Password123!", null);
        when(userRepository.existsByEmailIgnoreCase("aarav@imcc.edu")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.register(request));
    }

    @Test
    void me_returnsUserResponseForPrincipal() {
        UUID id = UUID.randomUUID();
        User user = User.builder()
                .userId(id)
                .fullName("Aarav")
                .email("aarav@imcc.edu")
                .passwordHash("encoded-hash")
                .role(Role.STUDENT)
                .active(true)
                .createdAt(Instant.now())
                .build();
        CustomUserDetails principal = new CustomUserDetails(user);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        UserResponse result = authService.me(principal);

        assertNotNull(result);
        assertEquals(id, result.userId());
        assertEquals("aarav@imcc.edu", result.email());
    }
}
