package com.careercompass.coding;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodingSubmissionRepository extends JpaRepository<CodingSubmission, Long> {

    List<CodingSubmission> findByAssessment_AssessmentIdOrderBySubmissionIdDesc(UUID assessmentId);
}
