package com.careercompass.career;

import com.careercompass.career.dto.CareerOptionDto;
import com.careercompass.career.dto.CareerSelectionRequest;
import com.careercompass.career.dto.StudentSelectionResponse;
import com.careercompass.security.CustomUserDetails;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/careers")
@RequiredArgsConstructor
public class CareerController {

    private final CareerService careerService;

    @GetMapping
    public ResponseEntity<List<CareerOptionDto>> getAllCareers() {
        return ResponseEntity.ok(careerService.getAllCareers());
    }

    @GetMapping("/selection")
    public ResponseEntity<StudentSelectionResponse> getStudentSelection(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(careerService.getStudentSelection(principal.getUserId()));
    }

    @PutMapping("/selection")
    public ResponseEntity<StudentSelectionResponse> saveStudentSelection(
            @AuthenticationPrincipal CustomUserDetails principal, @Valid @RequestBody CareerSelectionRequest request) {
        return ResponseEntity.ok(careerService.saveStudentSelection(principal.getUserId(), request));
    }

    @DeleteMapping("/selection")
    public ResponseEntity<StudentSelectionResponse> resetStudentSelection(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(careerService.resetStudentSelection(principal.getUserId()));
    }
}
