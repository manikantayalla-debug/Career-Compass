package com.careercompass.roadmap;

import com.careercompass.career.Topic;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds curated official documentation and tutorial links into {@code learning_resources}
 * and {@code topic_resources} when empty, matching existing topics by name/technology.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LearningResourceSeeder implements ApplicationRunner {

    private final LearningResourceRepository learningResourceRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private record ResourceSeed(String keyword, String title, String url, ResourceType type) {}

    private static final List<ResourceSeed> SEEDS = List.of(
            new ResourceSeed(
                    "rest",
                    "RESTful API Design & HTTP Semantics (MDN)",
                    "https://developer.mozilla.org/en-US/docs/Web/HTTP/Methods",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "idempoten",
                    "HTTP Methods & Idempotency (MDN)",
                    "https://developer.mozilla.org/en-US/docs/Glossary/Idempotent",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "http",
                    "HTTP Status Codes & Methods Reference (MDN)",
                    "https://developer.mozilla.org/en-US/docs/Web/HTTP/Status",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "spring", "Spring Boot Official Guides", "https://spring.io/guides", ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "jpa",
                    "Spring Data JPA Reference Documentation",
                    "https://docs.spring.io/spring-data/jpa/reference/",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "security",
                    "Spring Security Architecture & JWT Guide",
                    "https://spring.io/guides/topicals/spring-security-architecture",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "java",
                    "Oracle Java Tutorials & Language Guide",
                    "https://dev.java/learn/",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "sql",
                    "PostgreSQL Tutorial & SQL Queries",
                    "https://www.postgresql.org/docs/current/tutorial.html",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "database",
                    "PostgreSQL Documentation",
                    "https://www.postgresql.org/docs/current/index.html",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "javascript",
                    "MDN JavaScript Guide & Async Patterns",
                    "https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "async",
                    "MDN Asynchronous JavaScript Guide",
                    "https://developer.mozilla.org/en-US/docs/Learn_web_development/Extensions/Async_JS",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "react",
                    "React Official Learn Documentation",
                    "https://react.dev/learn",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "node",
                    "Node.js Official Learn Guides",
                    "https://nodejs.org/en/learn/getting-started/introduction-to-nodejs",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "html",
                    "MDN HTML & CSS Learning Path",
                    "https://developer.mozilla.org/en-US/docs/Learn_web_development",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "css",
                    "MDN CSS Layout & Flexbox Guide",
                    "https://developer.mozilla.org/en-US/docs/Web/CSS/CSS_flexible_box_layout",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "python",
                    "Official Python 3 Tutorial",
                    "https://docs.python.org/3/tutorial/",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "git",
                    "Pro Git Book (Official Git Documentation)",
                    "https://git-scm.com/book/en/v2",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "docker",
                    "Docker Official Getting Started Guide",
                    "https://docs.docker.com/get-started/",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "linux",
                    "Linux Command Line Basics (Ubuntu)",
                    "https://ubuntu.com/tutorials/command-line-for-beginners",
                    ResourceType.ARTICLE),
            new ResourceSeed(
                    "aws",
                    "AWS Cloud Practitioner Essentials",
                    "https://aws.amazon.com/getting-started/",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "network",
                    "Computer Networking Basics (MDN)",
                    "https://developer.mozilla.org/en-US/docs/Learn_web_development/Howto/Web_mechanics/How_does_the_Internet_work",
                    ResourceType.ARTICLE),
            new ResourceSeed(
                    "array",
                    "NeetCode Arrays & Hashing Practice Guide",
                    "https://neetcode.io/roadmap",
                    ResourceType.PRACTICE),
            new ResourceSeed(
                    "data structure",
                    "NeetCode Data Structures & Algorithms Roadmap",
                    "https://neetcode.io/roadmap",
                    ResourceType.PRACTICE),
            new ResourceSeed(
                    "algorithm",
                    "NeetCode Algorithms Practice Roadmap",
                    "https://neetcode.io/roadmap",
                    ResourceType.PRACTICE),
            new ResourceSeed(
                    "machine learning",
                    "Google Machine Learning Crash Course",
                    "https://developers.google.com/machine-learning/crash-course",
                    ResourceType.ARTICLE),
            new ResourceSeed(
                    "statistic",
                    "Khan Academy Statistics & Probability",
                    "https://www.khanacademy.org/math/statistics-probability",
                    ResourceType.ARTICLE),
            new ResourceSeed(
                    "numpy",
                    "NumPy Quickstart Official Guide",
                    "https://numpy.org/doc/stable/user/quickstart.html",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "pandas",
                    "Pandas 10 Minutes Official Guide",
                    "https://pandas.pydata.org/docs/user_guide/10min.html",
                    ResourceType.DOCUMENTATION),
            new ResourceSeed(
                    "flutter",
                    "Flutter Official Documentation",
                    "https://docs.flutter.dev/",
                    ResourceType.DOCUMENTATION));

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Topic> topics = entityManager
                .createQuery(
                        """
                        select tp from Topic tp
                        join fetch tp.skill s
                        join fetch s.technology tech
                        """,
                        Topic.class)
                .getResultList();

        if (topics.isEmpty()) {
            return;
        }

        java.util.Map<String, LearningResource> existingByUrl = new java.util.HashMap<>();
        java.util.Set<Long> coveredTopicIds = new java.util.HashSet<>();
        for (LearningResource lr : learningResourceRepository.findAll()) {
            existingByUrl.put(lr.getResourceUrl(), lr);
            for (Topic t : lr.getTopics()) {
                coveredTopicIds.add(t.getTopicId());
            }
        }

        int linkedCount = 0;
        for (ResourceSeed seed : SEEDS) {
            LearningResource resource = existingByUrl.getOrDefault(
                    seed.url(),
                    LearningResource.builder()
                            .resourceTitle(seed.title())
                            .resourceUrl(seed.url())
                            .resourceType(seed.type())
                            .build());

            boolean changed = false;
            for (Topic tp : topics) {
                if (coveredTopicIds.contains(tp.getTopicId())) {
                    continue;
                }
                String haystack = (tp.getTopicName()
                                + " "
                                + tp.getSkill().getSkillName()
                                + " "
                                + tp.getSkill().getTechnology().getTechnologyName())
                        .toLowerCase(Locale.ROOT);
                if (haystack.contains(seed.keyword())) {
                    resource.getTopics().add(tp);
                    coveredTopicIds.add(tp.getTopicId());
                    linkedCount++;
                    changed = true;
                }
            }

            if (changed && !resource.getTopics().isEmpty()) {
                learningResourceRepository.save(resource);
                existingByUrl.put(resource.getResourceUrl(), resource);
            }
        }

        String generalUrl = "https://roadmap.sh/";
        LearningResource generalGuide = existingByUrl.getOrDefault(
                generalUrl,
                LearningResource.builder()
                        .resourceTitle("Developer Roadmaps & Core Concept Guides (roadmap.sh)")
                        .resourceUrl(generalUrl)
                        .resourceType(ResourceType.ARTICLE)
                        .build());
        boolean generalChanged = false;
        for (Topic tp : topics) {
            if (!coveredTopicIds.contains(tp.getTopicId())) {
                generalGuide.getTopics().add(tp);
                coveredTopicIds.add(tp.getTopicId());
                linkedCount++;
                generalChanged = true;
            }
        }
        if (generalChanged && !generalGuide.getTopics().isEmpty()) {
            learningResourceRepository.save(generalGuide);
        }

        if (linkedCount > 0) {
            log.info("Seeded learning resources with {} new topic associations", linkedCount);
        }
    }
}
