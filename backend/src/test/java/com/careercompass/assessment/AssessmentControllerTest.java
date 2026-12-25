package com.careercompass.assessment;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careercompass.assessment.dto.LatestAssessmentSummaryResponse;
import com.careercompass.common.exception.ResourceNotFoundException;
import com.careercompass.config.SecurityConfig;
import com.careercompass.progress.ProgressService;
import com.careercompass.security.CustomUserDetails;
import com.careercompass.security.CustomUserDetailsService;
import com.careercompass.security.JwtService;
import com.careercompass.security.RestAccessDeniedHandler;
import com.careercompass.security.RestAuthenticationEntryPoint;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AssessmentController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class AssessmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssessmentService assessmentService;

    @MockitoBean
    private ProgressService progressService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void startAssessment_withoutAuth_returns401Json() throws Exception {
        mockMvc.perform(post("/api/assessments/start"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void getLatestSummary_withStudentAuth_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        CustomUserDetails principal = new CustomUserDetails(User.builder()
                .userId(userId)
                .email("aarav@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());

        when(assessmentService.getLatestSummary(userId)).thenReturn(LatestAssessmentSummaryResponse.none());

        mockMvc.perform(get("/api/assessments/latest").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAssessment").value(false));
    }

    @Test
    void getResult_forAnotherUsersAssessment_returns404Json() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID otherAssessmentId = UUID.randomUUID();
        CustomUserDetails principal = new CustomUserDetails(User.builder()
                .userId(userId)
                .email("aarav@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());

        when(assessmentService.getResult(userId, otherAssessmentId))
                .thenThrow(new ResourceNotFoundException("Assessment not found"));

        mockMvc.perform(get("/api/assessments/{id}/result", otherAssessmentId).with(user(principal)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Assessment not found"));
    }
}
