package com.careercompass.skillgap;

import com.careercompass.assessment.Assessment;
import com.careercompass.career.Skill;
import com.careercompass.career.Topic;
import com.careercompass.user.User;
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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "skill_gaps")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkillGap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "gap_id", nullable = false, updatable = false)
    private Long gapId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id")
    private Topic topic;

    @Column(name = "performance_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal performancePercentage;

    @Enumerated(EnumType.STRING)
    @Column(name = "performance_level", nullable = false, length = 15)
    private PerformanceLevel performanceLevel;

    @Column(name = "identified_at")
    private Instant identifiedAt;

    @PrePersist
    protected void onCreate() {
        if (this.identifiedAt == null) {
            this.identifiedAt = Instant.now();
        }
    }
}
