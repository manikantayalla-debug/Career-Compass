package com.careercompass.skillgap;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careercompass.config.SecurityConfig;
import com.careercompass.security.CustomUserDetails;
import com.careercompass.security.CustomUserDetailsService;
import com.careercompass.security.JwtService;
import com.careercompass.security.RestAccessDeniedHandler;
import com.careercompass.security.RestAuthenticationEntryPoint;
import com.careercompass.skillgap.dto.SkillGapSummaryResponse;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SkillGapController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class SkillGapControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SkillGapService skillGapService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void skillGaps_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/skill-gaps")).andExpect(status().isUnauthorized());
    }

    @Test
    void skillGaps_withStudentAuth_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        CustomUserDetails student = new CustomUserDetails(User.builder()
                .userId(userId)
                .email("student@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());

        when(skillGapService.getSkillGapSummary(userId)).thenReturn(SkillGapSummaryResponse.empty("Java Backend"));

        mockMvc.perform(get("/api/skill-gaps").with(user(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.careerName").value("Java Backend"));
    }
}
