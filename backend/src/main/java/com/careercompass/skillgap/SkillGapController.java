package com.careercompass.skillgap;

import com.careercompass.security.CustomUserDetails;
import com.careercompass.skillgap.dto.DashboardResponse;
import com.careercompass.skillgap.dto.SkillGapSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SkillGapController {

    private final SkillGapService skillGapService;

    @GetMapping("/skill-gaps")
    public ResponseEntity<SkillGapSummaryResponse> getSkillGaps(@AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(skillGapService.getSkillGapSummary(principal.getUserId()));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(@AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(skillGapService.getDashboard(principal.getUserId()));
    }
}
