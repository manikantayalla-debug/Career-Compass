package com.careercompass.career;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CareerDataSeeder implements ApplicationRunner {

    private final CareerRepository careerRepository;
    private final TechnologyRepository technologyRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (careerRepository.count() > 0) {
            return;
        }

        seedCareer(
                "Full Stack Web Developer",
                "Build responsive websites, web apps, and interactive user interfaces.",
                CareerType.TECH,
                List.of("HTML & CSS", "JavaScript", "React", "Node.js", "SQL", "Git & GitHub"));

        seedCareer(
                "Java Backend Developer",
                "Design scalable APIs, microservices, and backend systems with Java and Spring Boot.",
                CareerType.TECH,
                List.of(
                        "Core Java",
                        "Spring Boot",
                        "REST APIs",
                        "SQL",
                        "Data Structures & Algorithms",
                        "Git & GitHub"));

        seedCareer(
                "Data & AI Engineer",
                "Analyze datasets, build ML pipelines, and work with statistical models in Python.",
                CareerType.TECH,
                List.of("Python", "NumPy & Pandas", "Machine Learning", "SQL", "Statistics", "Git & GitHub"));

        seedCareer(
                "Mobile App Developer",
                "Design and build cross-platform mobile applications for iOS and Android.",
                CareerType.TECH,
                List.of("JavaScript", "React Native", "Flutter", "REST APIs", "Git & GitHub"));

        seedCareer(
                "Cloud & DevOps Engineer",
                "Deploy, containerize, monitor, and scale cloud services and CI/CD pipelines.",
                CareerType.TECH,
                List.of("Linux", "Docker", "AWS", "Networking", "Python"));
    }

    private void seedCareer(String name, String description, CareerType type, List<String> technologies) {
        Career career = careerRepository.save(Career.builder()
                .careerName(name)
                .description(description)
                .careerType(type)
                .build());

        List<Technology> techEntities = technologies.stream()
                .map(techName -> Technology.builder()
                        .career(career)
                        .technologyName(techName)
                        .build())
                .toList();
        technologyRepository.saveAll(techEntities);
    }
}
