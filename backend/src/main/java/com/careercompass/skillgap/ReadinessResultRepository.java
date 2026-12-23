package com.careercompass.skillgap;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReadinessResultRepository extends JpaRepository<ReadinessResult, Long> {

    Optional<ReadinessResult> findByAssessment_AssessmentId(UUID assessmentId);

    Optional<ReadinessResult> findFirstByUser_UserIdOrderByEvaluatedAtDesc(UUID userId);

    void deleteByAssessment_AssessmentId(UUID assessmentId);
}
