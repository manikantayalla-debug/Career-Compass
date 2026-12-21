package com.careercompass.coding;

import com.careercompass.assessment.Difficulty;
import com.careercompass.career.Topic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "coding_questions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CodingQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "coding_id", nullable = false, updatable = false)
    private Long codingId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private Topic topic;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false, length = 15)
    @Builder.Default
    private Difficulty difficulty = Difficulty.MEDIUM;

    @Column(name = "problem_statement", nullable = false)
    private String problemStatement;

    @Column(name = "input_format", nullable = false)
    private String inputFormat;

    @Column(name = "output_format", nullable = false)
    private String outputFormat;

    @Column(name = "constraints")
    private String constraints;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "starter_code", columnDefinition = "jsonb")
    private Map<String, String> starterCode;

    @Column(name = "time_limit_ms", nullable = false)
    @Builder.Default
    private Integer timeLimitMs = 2000;

    @Column(name = "memory_limit_mb", nullable = false)
    @Builder.Default
    private Integer memoryLimitMb = 256;

    @Column(name = "points", nullable = false)
    @Builder.Default
    private Integer points = 10;

    @Enumerated(EnumType.STRING)
    @Column(name = "assessment_mode", nullable = false, length = 30)
    @Builder.Default
    private AssessmentMode assessmentMode = AssessmentMode.CODE_EXECUTION;

    @Enumerated(EnumType.STRING)
    @Column(name = "evaluation_mode", nullable = false, length = 30)
    @Builder.Default
    private EvaluationMode evaluationMode = EvaluationMode.PISTON_CONSOLE;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
