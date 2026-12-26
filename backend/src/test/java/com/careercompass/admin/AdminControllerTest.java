package com.careercompass.admin;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careercompass.admin.dto.AdminDashboardResponse;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminService adminService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void dashboard_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void dashboard_withStudentRole_returns403() throws Exception {
        CustomUserDetails student = new CustomUserDetails(User.builder()
                .userId(UUID.randomUUID())
                .email("student@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());

        mockMvc.perform(get("/api/admin/dashboard").with(user(student))).andExpect(status().isForbidden());
    }

    @Test
    void dashboard_withAdminRole_returns200() throws Exception {
        CustomUserDetails admin = new CustomUserDetails(User.builder()
                .userId(UUID.randomUUID())
                .email("admin@imcc.edu")
                .passwordHash("hash")
                .role(Role.ADMIN)
                .active(true)
                .build());

        when(adminService.getDashboardSummary()).thenReturn(new AdminDashboardResponse(10L, 5L, 72, 20L, List.of()));

        mockMvc.perform(get("/api/admin/dashboard").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeStudents").value(10));
    }
}
