package com.careercompass.roadmap;

import com.careercompass.coding.dto.CodingProblemDto;
import com.careercompass.roadmap.dto.PracticeCodeRequest;
import com.careercompass.roadmap.dto.PracticeCodeResponse;
import com.careercompass.roadmap.dto.PracticeMcqResponse;
import com.careercompass.roadmap.dto.PracticeMcqSubmitRequest;
import com.careercompass.roadmap.dto.PracticeMcqSubmitResponse;
import com.careercompass.roadmap.dto.RoadmapResponse;
import com.careercompass.security.CustomUserDetails;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/roadmap")
@RequiredArgsConstructor
public class RoadmapController {

    private final RoadmapService roadmapService;
    private final Map<UUID, Object> userLocks = new ConcurrentHashMap<>();

    @GetMapping
    public ResponseEntity<RoadmapResponse> getActiveRoadmap(@AuthenticationPrincipal CustomUserDetails principal) {
        UUID userId = principal.getUserId();
        synchronized (userLocks.computeIfAbsent(userId, k -> new Object())) {
            return ResponseEntity.ok(roadmapService.getActiveRoadmap(userId));
        }
    }

    @PostMapping("/generate")
    public ResponseEntity<RoadmapResponse> generateRoadmap(@AuthenticationPrincipal CustomUserDetails principal) {
        UUID userId = principal.getUserId();
        synchronized (userLocks.computeIfAbsent(userId, k -> new Object())) {
            return ResponseEntity.ok(roadmapService.regenerateRoadmap(userId));
        }
    }

    @PatchMapping("/tasks/{taskId}/toggle")
    public ResponseEntity<RoadmapResponse> toggleTask(
            @AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long taskId) {
        return ResponseEntity.ok(roadmapService.toggleTaskCompletion(principal.getUserId(), taskId));
    }

    @GetMapping("/tasks/{taskId}/mcqs")
    public ResponseEntity<PracticeMcqResponse> getPracticeMcqs(
            @AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long taskId) {
        return ResponseEntity.ok(roadmapService.getPracticeMcqs(principal.getUserId(), taskId));
    }

    @PostMapping("/tasks/{taskId}/mcqs/submit")
    public ResponseEntity<PracticeMcqSubmitResponse> submitPracticeMcqs(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long taskId,
            @RequestBody PracticeMcqSubmitRequest request) {
        return ResponseEntity.ok(roadmapService.submitPracticeMcqs(principal.getUserId(), taskId, request));
    }

    @GetMapping("/tasks/{taskId}/coding")
    public ResponseEntity<CodingProblemDto> getPracticeCoding(
            @AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long taskId) {
        return ResponseEntity.ok(roadmapService.getPracticeCodingProblem(principal.getUserId(), taskId));
    }

    @PostMapping("/tasks/{taskId}/coding/run")
    public ResponseEntity<PracticeCodeResponse> runPracticeCode(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long taskId,
            @Valid @RequestBody PracticeCodeRequest request) {
        return ResponseEntity.ok(roadmapService.executePracticeCode(principal.getUserId(), taskId, request, true));
    }

    @PostMapping("/tasks/{taskId}/coding/submit")
    public ResponseEntity<PracticeCodeResponse> submitPracticeCode(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long taskId,
            @Valid @RequestBody PracticeCodeRequest request) {
        return ResponseEntity.ok(roadmapService.executePracticeCode(principal.getUserId(), taskId, request, false));
    }
}
