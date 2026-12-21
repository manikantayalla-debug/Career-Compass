package com.careercompass.coding;

import com.careercompass.assessment.Assessment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "coding_submissions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CodingSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "submission_id", nullable = false, updatable = false)
    private Long submissionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coding_id", nullable = false)
    private CodingQuestion codingQuestion;

    @Column(name = "submitted_code", nullable = false)
    private String submittedCode;

    @Column(name = "language", nullable = false, length = 40)
    private String language;

    @Column(name = "test_cases_passed", nullable = false)
    @Builder.Default
    private int testCasesPassed = 0;

    @Column(name = "total_test_cases", nullable = false)
    @Builder.Default
    private int totalTestCases = 0;

    @Column(name = "execution_status", nullable = false, length = 40)
    private String executionStatus;

    @Column(name = "execution_time_ms", precision = 10, scale = 2)
    private BigDecimal executionTimeMs;

    @Column(name = "stdout")
    private String stdout;

    @Column(name = "stderr")
    private String stderr;

    @Column(name = "score_awarded", precision = 7, scale = 2)
    @Builder.Default
    private BigDecimal scoreAwarded = BigDecimal.ZERO;
}
