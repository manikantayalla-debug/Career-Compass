package com.careercompass.assessment;

import com.careercompass.admin.dto.AssessmentTimeLimitsDto;
import com.careercompass.assessment.dto.AssessmentResultResponse;
import com.careercompass.assessment.dto.AssessmentSessionResponse;
import com.careercompass.assessment.dto.LatestAssessmentSummaryResponse;
import com.careercompass.assessment.dto.LogViolationRequest;
import com.careercompass.assessment.dto.SaveAnswerRequest;
import com.careercompass.assessment.dto.SubmitAssessmentRequest;
import com.careercompass.assessment.dto.ViolationResponse;
import com.careercompass.progress.ProgressService;
import com.careercompass.security.CustomUserDetails;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assessments")
@RequiredArgsConstructor
public class AssessmentController {

    private final AssessmentService assessmentService;
    private final ProgressService progressService;

    @PostMapping("/start")
    public ResponseEntity<AssessmentSessionResponse> startOrResumeBaseline(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(assessmentService.startOrResumeBaseline(principal.getUserId()));
    }

    @PostMapping("/reassessment/start")
    public ResponseEntity<AssessmentSessionResponse> startOrResumeReassessment(
            @AuthenticationPrincipal CustomUserDetails principal) {
        progressService.assertReassessmentEligible(principal.getUserId());
        return ResponseEntity.ok(assessmentService.startOrResumeReassessment(principal.getUserId()));
    }

    @PutMapping("/{assessmentId}/answers")
    public ResponseEntity<Void> saveAnswer(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody SaveAnswerRequest request) {
        assessmentService.saveAnswer(principal.getUserId(), assessmentId, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{assessmentId}/violations")
    public ResponseEntity<ViolationResponse> logViolation(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody LogViolationRequest request) {
        return ResponseEntity.ok(assessmentService.logViolation(principal.getUserId(), assessmentId, request));
    }

    @PostMapping("/{assessmentId}/submit")
    public ResponseEntity<AssessmentResultResponse> submitAssessment(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID assessmentId,
            @RequestBody(required = false) SubmitAssessmentRequest request) {
        return ResponseEntity.ok(assessmentService.submitAssessment(principal.getUserId(), assessmentId, request));
    }

    @GetMapping("/time-limits")
    public ResponseEntity<AssessmentTimeLimitsDto> getTimeLimits() {
        return ResponseEntity.ok(assessmentService.getTimeLimits());
    }

    @GetMapping("/latest")
    public ResponseEntity<LatestAssessmentSummaryResponse> getLatestSummary(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(assessmentService.getLatestSummary(principal.getUserId()));
    }

    @GetMapping("/{assessmentId}/result")
    public ResponseEntity<AssessmentResultResponse> getResult(
            @AuthenticationPrincipal CustomUserDetails principal, @PathVariable UUID assessmentId) {
        return ResponseEntity.ok(assessmentService.getResult(principal.getUserId(), assessmentId));
    }
}
