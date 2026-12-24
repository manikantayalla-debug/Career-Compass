package com.careercompass.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Ensures performance indexes exist in PostgreSQL on startup without relaxing
 * {@code spring.jpa.hibernate.ddl-auto=validate}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.db.auto-indexes", havingValue = "true", matchIfMissing = true)
public class DatabaseIndexInitializer implements ApplicationRunner {

    static final List<String> POSTGRES_INDEX_STATEMENTS = List.of(
            "CREATE INDEX IF NOT EXISTS idx_assessments_user_started ON assessments (user_id, started_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_assessments_user_status_started ON assessments (user_id, status, started_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_mcq_responses_assessment_question ON mcq_responses (assessment_id, question_id)",
            "CREATE INDEX IF NOT EXISTS idx_coding_submissions_assessment_coding ON coding_submissions (assessment_id, coding_id)",
            "CREATE INDEX IF NOT EXISTS idx_assessment_violations_assessment ON assessment_violations (assessment_id)",
            "CREATE INDEX IF NOT EXISTS idx_skill_gaps_assessment ON skill_gaps (assessment_id)",
            "CREATE INDEX IF NOT EXISTS idx_readiness_assessment ON readiness_results (assessment_id)",
            "CREATE INDEX IF NOT EXISTS idx_test_cases_coding_hidden ON test_cases (coding_id, is_hidden)",
            "CREATE INDEX IF NOT EXISTS idx_mcq_questions_topic_active ON mcq_questions (topic_id, is_active)",
            "CREATE INDEX IF NOT EXISTS idx_coding_questions_topic_active ON coding_questions (topic_id, is_active)",
            "CREATE INDEX IF NOT EXISTS idx_user_career_profiles_user_primary ON user_career_profiles (user_id, is_primary)",
            "CREATE INDEX IF NOT EXISTS idx_technologies_career ON technologies (career_id)",
            "CREATE INDEX IF NOT EXISTS idx_skills_technology ON skills (technology_id)",
            "CREATE INDEX IF NOT EXISTS idx_topics_skill ON topics (skill_id)",
            "CREATE INDEX IF NOT EXISTS idx_roadmaps_user_status ON roadmaps (user_id, status, created_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_roadmap_topics_roadmap ON roadmap_topics (roadmap_id, sequence_order)",
            "CREATE INDEX IF NOT EXISTS idx_practice_progress_user_topic ON practice_progress (user_id, roadmap_topic_id)");

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        if (!isPostgreSql()) {
            log.debug("Skipping PostgreSQL index initialization for non-PostgreSQL datasource");
            return;
        }
        for (String ddl : POSTGRES_INDEX_STATEMENTS) {
            jdbcTemplate.execute(ddl);
        }
        log.info("Verified {} PostgreSQL performance indexes", POSTGRES_INDEX_STATEMENTS.size());
    }

    private boolean isPostgreSql() {
        DataSource dataSource = jdbcTemplate.getDataSource();
        if (dataSource == null) {
            return false;
        }
        try (Connection connection = dataSource.getConnection()) {
            String productName = connection.getMetaData().getDatabaseProductName();
            return productName != null && productName.toLowerCase().contains("postgresql");
        } catch (SQLException ex) {
            log.warn("Could not inspect database product name for index initialization: {}", ex.getMessage());
            return false;
        }
    }
}
