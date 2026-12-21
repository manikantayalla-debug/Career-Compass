package com.careercompass.assessment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface McqResponseRepository extends JpaRepository<McqResponse, Long> {

    List<McqResponse> findByAssessment_AssessmentId(UUID assessmentId);

    Optional<McqResponse> findByAssessment_AssessmentIdAndQuestion_QuestionId(UUID assessmentId, Long questionId);
}
