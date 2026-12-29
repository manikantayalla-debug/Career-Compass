package com.careercompass.career;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careercompass.career.dto.CareerOptionDto;
import com.careercompass.career.dto.StudentSelectionResponse;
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

@WebMvcTest(CareerController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class CareerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CareerService careerService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void getCareers_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/careers")).andExpect(status().isUnauthorized());
    }

    @Test
    void getCareers_withStudentAuth_returns200() throws Exception {
        CustomUserDetails student = buildStudent(UUID.randomUUID());
        when(careerService.getAllCareers())
                .thenReturn(List.of(new CareerOptionDto(1L, "Java Backend", "APIs", CareerType.TECH, List.of())));

        mockMvc.perform(get("/api/careers").with(user(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Java Backend"));
    }

    @Test
    void getSelection_withStudentAuth_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        CustomUserDetails student = buildStudent(userId);
        when(careerService.getStudentSelection(userId)).thenReturn(StudentSelectionResponse.incomplete());

        mockMvc.perform(get("/api/careers/selection").with(user(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onboardingComplete").value(false));
    }

    @Test
    void saveSelection_withEmptyTechnologies_returns400() throws Exception {
        CustomUserDetails student = buildStudent(UUID.randomUUID());

        mockMvc.perform(
                        put("/api/careers/selection")
                                .with(user(student))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"careerId":1,"technologyIds":[]}
                                """))
                .andExpect(status().isBadRequest());
    }

    private CustomUserDetails buildStudent(UUID userId) {
        return new CustomUserDetails(User.builder()
                .userId(userId)
                .email("student@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());
    }
}
