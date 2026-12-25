package com.careercompass.progress;

import com.careercompass.progress.dto.ReassessmentEligibilityResponse;
import com.careercompass.progress.dto.ResultsProgressResponse;
import com.careercompass.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/progress")
@RequiredArgsConstructor
public class ProgressController {

    private final ProgressService progressService;

    @GetMapping("/reassessment-eligibility")
    public ResponseEntity<ReassessmentEligibilityResponse> getReassessmentEligibility(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(progressService.getReassessmentEligibility(principal.getUserId()));
    }

    @GetMapping("/results")
    public ResponseEntity<ResultsProgressResponse> getResultsProgress(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(progressService.getResultsProgress(principal.getUserId()));
    }
}
