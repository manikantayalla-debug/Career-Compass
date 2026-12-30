package com.careercompass.coding;

import com.careercompass.coding.dto.CodingExecutionResponse;
import com.careercompass.coding.dto.CodingSessionResponse;
import com.careercompass.coding.dto.CodingStatusResponse;
import com.careercompass.coding.dto.RunCodeRequest;
import com.careercompass.security.CustomUserDetails;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coding")
@RequiredArgsConstructor
public class CodingController {

    private final CodingService codingService;

    @GetMapping("/status")
    public ResponseEntity<CodingStatusResponse> getCodingStatus(@AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(codingService.getCodingStatus(principal.getUserId()));
    }

    @PostMapping("/start")
    public ResponseEntity<CodingSessionResponse> startOrResumeCoding(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(codingService.startOrResumeCoding(principal.getUserId()));
    }

    @PostMapping("/{assessmentId}/run")
    public ResponseEntity<CodingExecutionResponse> runSampleCases(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody RunCodeRequest request) {
        return ResponseEntity.ok(codingService.runSampleCases(principal.getUserId(), assessmentId, request));
    }

    @PostMapping("/{assessmentId}/submit")
    public ResponseEntity<CodingExecutionResponse> submitCode(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody RunCodeRequest request) {
        return ResponseEntity.ok(codingService.submitCode(principal.getUserId(), assessmentId, request));
    }

    @PostMapping("/{assessmentId}/finish")
    public ResponseEntity<Void> finishCoding(
            @AuthenticationPrincipal CustomUserDetails principal, @PathVariable UUID assessmentId) {
        codingService.finishCoding(principal.getUserId(), assessmentId);
        return ResponseEntity.noContent().build();
    }
}
