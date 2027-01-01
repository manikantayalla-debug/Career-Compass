package com.careercompass.admin;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.careercompass.admin.dto.AdminDashboardResponse;
import com.careercompass.admin.dto.AdminStudentDetailResponse;
import com.careercompass.admin.dto.AdminStudentItemDto;
import com.careercompass.config.SecurityConfig;
import com.careercompass.security.CustomUserDetails;
import com.careercompass.security.CustomUserDetailsService;
import com.careercompass.security.JwtService;
import com.careercompass.security.RestAccessDeniedHandler;
import com.careercompass.security.RestAuthenticationEntryPoint;
import com.careercompass.skillgap.ReadinessStatus;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import java.math.BigDecimal;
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

    @Test
    void usersEndpoints_requireAdminAndReturnExpectedStatuses() throws Exception {
        UUID studentId = UUID.randomUUID();
        CustomUserDetails student = new CustomUserDetails(User.builder()
                .userId(UUID.randomUUID())
                .email("student@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .active(true)
                .build());
        CustomUserDetails admin = new CustomUserDetails(User.builder()
                .userId(UUID.randomUUID())
                .email("admin@imcc.edu")
                .passwordHash("hash")
                .role(Role.ADMIN)
                .active(true)
                .build());

        when(adminService.getStudents())
                .thenReturn(List.of(new AdminStudentItemDto(
                        studentId, "Student One", "s1@imcc.edu", "PRN1", "Not onboarded", 0, null)));
        when(adminService.getStudentDetail(studentId))
                .thenReturn(new AdminStudentDetailResponse(
                        studentId,
                        "Student One",
                        "s1@imcc.edu",
                        "PRN1",
                        "Java Backend",
                        null,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        ReadinessStatus.NOT_READY,
                        0,
                        0,
                        0,
                        List.of(),
                        List.of(),
                        List.of()));

        mockMvc.perform(delete("/api/admin/users/" + studentId).with(user(student)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("s1@imcc.edu"));

        mockMvc.perform(get("/api/admin/users/" + studentId).with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.careerName").value("Java Backend"));

        mockMvc.perform(post("/api/admin/users/" + studentId + "/reset").with(user(admin)))
                .andExpect(status().isNoContent());
        verify(adminService).resetStudentProgress(studentId);

        mockMvc.perform(delete("/api/admin/users/" + studentId).with(user(admin)))
                .andExpect(status().isNoContent());
        verify(adminService).deleteStudent(studentId);
    }
}
