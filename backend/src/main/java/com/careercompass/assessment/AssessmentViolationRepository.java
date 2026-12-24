package com.careercompass.assessment;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentViolationRepository extends JpaRepository<AssessmentViolation, Long> {

    @EntityGraph(attributePaths = {"assessment", "assessment.user"})
    List<AssessmentViolation> findTop25ByOrderByLoggedAtDesc();
}
