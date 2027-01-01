package com.careercompass.admin;

import com.careercompass.admin.dto.AddTechnologyRequest;
import com.careercompass.admin.dto.AdminCodingItemDto;
import com.careercompass.admin.dto.AdminContentResponse;
import com.careercompass.admin.dto.AdminDashboardResponse;
import com.careercompass.admin.dto.AdminMcqItemDto;
import com.careercompass.admin.dto.AdminReportsResponse;
import com.careercompass.admin.dto.AdminStudentDetailResponse;
import com.careercompass.admin.dto.AdminStudentItemDto;
import com.careercompass.admin.dto.AssessmentTimeLimitsDto;
import com.careercompass.admin.dto.CreateCareerRequest;
import com.careercompass.admin.dto.SaveCodingQuestionRequest;
import com.careercompass.admin.dto.SaveMcqQuestionRequest;
import com.careercompass.career.dto.CareerOptionDto;
import com.careercompass.career.dto.TechnologyDto;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @PostMapping("/careers")
    public ResponseEntity<CareerOptionDto> createCareerTrack(@Valid @RequestBody CreateCareerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createCareerTrack(request));
    }

    @PostMapping("/careers/{careerId}/technologies")
    public ResponseEntity<TechnologyDto> addTechnologyToCareer(
            @PathVariable Long careerId, @Valid @RequestBody AddTechnologyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.addTechnologyToCareer(careerId, request));
    }

    @GetMapping("/reports")
    public ResponseEntity<AdminReportsResponse> getReports() {
        return ResponseEntity.ok(adminService.getReports());
    }

    @GetMapping("/settings/time-limits")
    public ResponseEntity<AssessmentTimeLimitsDto> getTimeLimits() {
        return ResponseEntity.ok(adminService.getTimeLimits());
    }

    @PutMapping("/settings/time-limits")
    public ResponseEntity<AssessmentTimeLimitsDto> updateTimeLimits(
            @Valid @RequestBody AssessmentTimeLimitsDto request) {
        return ResponseEntity.ok(adminService.updateTimeLimits(request));
    }

    @PostMapping("/questions/mcq")
    public ResponseEntity<AdminMcqItemDto> createMcqQuestion(@Valid @RequestBody SaveMcqQuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createMcqQuestion(request));
    }

    @PutMapping("/questions/mcq/{questionId}")
    public ResponseEntity<AdminMcqItemDto> updateMcqQuestion(
            @PathVariable Long questionId, @Valid @RequestBody SaveMcqQuestionRequest request) {
        return ResponseEntity.ok(adminService.updateMcqQuestion(questionId, request));
    }

    @PatchMapping("/questions/mcq/{questionId}/toggle")
    public ResponseEntity<AdminMcqItemDto> toggleMcqQuestion(@PathVariable Long questionId) {
        return ResponseEntity.ok(adminService.toggleMcqQuestion(questionId));
    }

    @DeleteMapping("/questions/mcq/{questionId}")
    public ResponseEntity<Void> deleteMcqQuestion(@PathVariable Long questionId) {
        adminService.deleteMcqQuestion(questionId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/questions/coding")
    public ResponseEntity<AdminCodingItemDto> createCodingQuestion(
            @Valid @RequestBody SaveCodingQuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createCodingQuestion(request));
    }

    @PutMapping("/questions/coding/{codingId}")
    public ResponseEntity<AdminCodingItemDto> updateCodingQuestion(
            @PathVariable Long codingId, @Valid @RequestBody SaveCodingQuestionRequest request) {
        return ResponseEntity.ok(adminService.updateCodingQuestion(codingId, request));
    }

    @PatchMapping("/questions/coding/{codingId}/toggle")
    public ResponseEntity<AdminCodingItemDto> toggleCodingQuestion(@PathVariable Long codingId) {
        return ResponseEntity.ok(adminService.toggleCodingQuestion(codingId));
    }

    @DeleteMapping("/questions/coding/{codingId}")
    public ResponseEntity<Void> deleteCodingQuestion(@PathVariable Long codingId) {
        adminService.deleteCodingQuestion(codingId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminStudentItemDto>> getStudents() {
        return ResponseEntity.ok(adminService.getStudents());
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<AdminStudentDetailResponse> getStudentDetail(@PathVariable UUID userId) {
        return ResponseEntity.ok(adminService.getStudentDetail(userId));
    }

    @PostMapping("/users/{userId}/reset")
    public ResponseEntity<Void> resetStudentProgress(@PathVariable UUID userId) {
        adminService.resetStudentProgress(userId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<Void> deleteStudent(@PathVariable UUID userId) {
        adminService.deleteStudent(userId);
        return ResponseEntity.noContent().build();
    }
}
