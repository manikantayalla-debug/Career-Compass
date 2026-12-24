package com.careercompass.assessment;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Service;

@Service
public class AssessmentSettingsService {

    public static final int DEFAULT_MCQ_DURATION_MINUTES = 20;
    public static final int DEFAULT_CODING_DURATION_MINUTES = 30;
    private static final Path SETTINGS_PATH = Paths.get("config", "assessment-settings.properties");

    private final AtomicInteger mcqDurationMinutes = new AtomicInteger(DEFAULT_MCQ_DURATION_MINUTES);
    private final AtomicInteger codingDurationMinutes = new AtomicInteger(DEFAULT_CODING_DURATION_MINUTES);

    @PostConstruct
    void loadFromDisk() {
        if (!Files.exists(SETTINGS_PATH)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(SETTINGS_PATH)) {
            props.load(in);
            mcqDurationMinutes.set(parseClamped(props.getProperty("mcqDurationMinutes"), DEFAULT_MCQ_DURATION_MINUTES));
            codingDurationMinutes.set(
                    parseClamped(props.getProperty("codingDurationMinutes"), DEFAULT_CODING_DURATION_MINUTES));
        } catch (IOException ignored) {
            // Fall back to defaults if settings file cannot be read
        }
    }

    public int getMcqDurationMinutes() {
        return mcqDurationMinutes.get();
    }

    public int getCodingDurationMinutes() {
        return codingDurationMinutes.get();
    }

    public synchronized void updateTimeLimits(int mcqMinutes, int codingMinutes) {
        int clampedMcq = clamp(mcqMinutes);
        int clampedCoding = clamp(codingMinutes);
        mcqDurationMinutes.set(clampedMcq);
        codingDurationMinutes.set(clampedCoding);
        saveToDisk(clampedMcq, clampedCoding);
    }

    private void saveToDisk(int mcqMinutes, int codingMinutes) {
        Properties props = new Properties();
        props.setProperty("mcqDurationMinutes", String.valueOf(mcqMinutes));
        props.setProperty("codingDurationMinutes", String.valueOf(codingMinutes));
        try {
            Path parent = SETTINGS_PATH.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(SETTINGS_PATH)) {
                props.store(out, "Career Compass Assessment Time Limits");
            }
        } catch (IOException ignored) {
            // In-memory settings still apply even if disk write fails
        }
    }

    private int parseClamped(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return clamp(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private int clamp(int minutes) {
        return Math.max(5, Math.min(180, minutes));
    }
}
