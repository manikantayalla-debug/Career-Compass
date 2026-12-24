package com.careercompass.roadmap;

import com.careercompass.coding.CodingQuestion;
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
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "roadmap_tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoadmapTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "task_id", nullable = false, updatable = false)
    private Long taskId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "roadmap_topic_id", nullable = false)
    private RoadmapTopic roadmapTopic;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 25)
    private RoadmapTaskType taskType;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "target_score_percentage")
    @Builder.Default
    private Integer targetScorePercentage = 70;

    @Column(name = "mcq_questions_count")
    @Builder.Default
    private Integer mcqQuestionsCount = 5;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coding_id")
    private CodingQuestion codingQuestion;

    @Column(name = "resource_url")
    private String resourceUrl;

    @Column(name = "is_completed", nullable = false)
    @Builder.Default
    private boolean completed = false;

    @Column(name = "student_score", precision = 5, scale = 2)
    private BigDecimal studentScore;

    @Column(name = "completed_at")
    private Instant completedAt;
}
