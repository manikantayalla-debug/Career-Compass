package com.careercompass.coding;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careercompass.coding.dto.CodingSessionResponse;
import com.careercompass.common.exception.ResourceNotFoundException;
import com.careercompass.config.SecurityConfig;
import com.careercompass.security.CustomUserDetails;
import com.careercompass.security.CustomUserDetailsService;
import com.careercompass.security.JwtService;
import com.careercompass.security.RestAccessDeniedHandler;
import com.careercompass.security.RestAuthenticationEntryPoint;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CodingController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class CodingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CodingService codingService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void startCoding_withoutAuth_returns401Json() throws Exception {
        mockMvc.perform(post("/api/coding/start"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void startCoding_withStudentAuth_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        CustomUserDetails principal = new CustomUserDetails(User.builder()
                .userId(userId)
                .email("aarav@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());

        when(codingService.startOrResumeCoding(userId))
                .thenReturn(new CodingSessionResponse(assessmentId, "Full Stack Web Developer", 0, 3, List.of()));

        mockMvc.perform(post("/api/coding/start").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentId").value(assessmentId.toString()))
                .andExpect(jsonPath("$.careerName").value("Full Stack Web Developer"));
    }

    @Test
    void submitCode_forAnotherUsersAssessment_returns404Json() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID otherAssessmentId = UUID.randomUUID();
        CustomUserDetails principal = new CustomUserDetails(User.builder()
                .userId(userId)
                .email("aarav@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());

        when(codingService.submitCode(eq(userId), eq(otherAssessmentId), any()))
                .thenThrow(new ResourceNotFoundException("Assessment not found"));

        mockMvc.perform(post("/api/coding/{id}/submit", otherAssessmentId)
                        .with(user(principal))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codingId\":1,\"language\":\"python\",\"code\":\"print(1)\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Assessment not found"));
    }
}
