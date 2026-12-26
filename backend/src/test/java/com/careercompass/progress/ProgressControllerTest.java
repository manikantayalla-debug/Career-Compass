package com.careercompass.progress;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careercompass.config.SecurityConfig;
import com.careercompass.progress.dto.ReassessmentEligibilityResponse;
import com.careercompass.security.CustomUserDetails;
import com.careercompass.security.CustomUserDetailsService;
import com.careercompass.security.JwtService;
import com.careercompass.security.RestAccessDeniedHandler;
import com.careercompass.security.RestAuthenticationEntryPoint;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProgressController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class ProgressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProgressService progressService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void eligibility_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/progress/reassessment-eligibility")).andExpect(status().isUnauthorized());
    }

    @Test
    void eligibility_withStudentAuth_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        CustomUserDetails student = new CustomUserDetails(User.builder()
                .userId(userId)
                .email("student@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());

        when(progressService.getReassessmentEligibility(userId))
                .thenReturn(new ReassessmentEligibilityResponse(
                        true,
                        "Eligible",
                        "Java Backend",
                        true,
                        BigDecimal.valueOf(70),
                        BigDecimal.valueOf(85),
                        true,
                        true,
                        4,
                        4,
                        100,
                        0,
                        null,
                        false));

        mockMvc.perform(get("/api/progress/reassessment-eligibility").with(user(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true));
    }
}
