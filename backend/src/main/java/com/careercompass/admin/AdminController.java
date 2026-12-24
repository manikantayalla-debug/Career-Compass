package com.careercompass.admin;

import com.careercompass.admin.dto.AdminCodingItemDto;
import com.careercompass.admin.dto.AdminContentResponse;
import com.careercompass.admin.dto.AdminDashboardResponse;
import com.careercompass.admin.dto.AdminMcqItemDto;
import com.careercompass.admin.dto.AdminReportsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardResponse> getDashboardSummary() {
        return ResponseEntity.ok(adminService.getDashboardSummary());
    }

    @GetMapping("/content")
    public ResponseEntity<AdminContentResponse> getContentSummary() {
        return ResponseEntity.ok(adminService.getContentSummary());
    }

    @GetMapping("/reports")
    public ResponseEntity<AdminReportsResponse> getReports() {
        return ResponseEntity.ok(adminService.getReports());
    }

    @PatchMapping("/questions/mcq/{questionId}/toggle")
    public ResponseEntity<AdminMcqItemDto> toggleMcqQuestion(@PathVariable Long questionId) {
        return ResponseEntity.ok(adminService.toggleMcqQuestion(questionId));
    }

    @PatchMapping("/questions/coding/{codingId}/toggle")
    public ResponseEntity<AdminCodingItemDto> toggleCodingQuestion(@PathVariable Long codingId) {
        return ResponseEntity.ok(adminService.toggleCodingQuestion(codingId));
    }
}
