package com.careercompass.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careercompass.auth.dto.AuthResponse;
import com.careercompass.auth.dto.UserResponse;
import com.careercompass.common.exception.DuplicateResourceException;
import com.careercompass.config.SecurityConfig;
import com.careercompass.security.CustomUserDetails;
import com.careercompass.security.CustomUserDetailsService;
import com.careercompass.security.JwtService;
import com.careercompass.security.RestAccessDeniedHandler;
import com.careercompass.security.RestAuthenticationEntryPoint;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void register_withValidPayload_returns201() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse userRes =
                new UserResponse(userId, "Riya Sharma", "riya@imcc.edu", Role.STUDENT, "PRN101", true, Instant.now());
        when(authService.register(any())).thenReturn(AuthResponse.bearer("jwt-token", 86400000L, userRes));

        mockMvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"fullName":"Riya Sharma","email":"riya@imcc.edu","password":"Password123!","prnRollNo":"PRN101"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.user.email").value("riya@imcc.edu"));
    }

    @Test
    void register_withInvalidEmail_returns400() throws Exception {
        mockMvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"fullName":"Riya","email":"not-an-email","password":"Password123!"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_withDuplicateEmail_returns409() throws Exception {
        when(authService.register(any()))
                .thenThrow(new DuplicateResourceException("An account with this email already exists"));

        mockMvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"fullName":"Riya Sharma","email":"riya@imcc.edu","password":"Password123!"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void me_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void me_withStudentAuth_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        CustomUserDetails student = new CustomUserDetails(User.builder()
                .userId(userId)
                .fullName("Riya Sharma")
                .email("riya@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());

        when(authService.me(any()))
                .thenReturn(new UserResponse(
                        userId, "Riya Sharma", "riya@imcc.edu", Role.STUDENT, "PRN101", true, Instant.now()));

        mockMvc.perform(get("/api/auth/me").with(user(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("riya@imcc.edu"));
    }
}
