package com.careercompass.roadmap;

import com.careercompass.assessment.McqOption;
import com.careercompass.roadmap.dto.RoadmapAiPlan;
import com.careercompass.roadmap.dto.RoadmapGenerationInput;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
public class GeminiRoadmapAiClient implements RoadmapAiClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public GeminiRoadmapAiClient(
            @Value("${app.gemini.api-key:}") String apiKey,
            @Value("${app.gemini.model:gemini-3.5-flash-lite}") String model,
            @Value("${app.gemini.url:https://generativelanguage.googleapis.com/v1beta/models}") String baseUrl) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model;
        this.baseUrl = baseUrl;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public Optional<AiGenerationResult> generateRoadmap(RoadmapGenerationInput input) {
        if (apiKey.isBlank()) {
            log.debug("GEMINI_API_KEY is not configured; using deterministic roadmap fallback");
            return Optional.empty();
        }

        try {
            log.info("Calling Gemini API ({}) for roadmap generation", model);
            String prompt = buildPrompt(input);
            Map<String, Object> requestBody = Map.of(
                    "contents",
                    List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                    "generationConfig",
                    Map.of(
                            "temperature",
                            0.3,
                            "responseMimeType",
                            "application/json",
                            "responseSchema",
                            buildResponseSchema()));

            String url = String.format("%s/%s:generateContent?key=%s", baseUrl, model, apiKey);
            String responseJson = restClient
                    .post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            if (responseJson == null || responseJson.isBlank()) {
                return Optional.empty();
            }

            JsonNode root = objectMapper.readTree(responseJson);
            String text = root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asText("");
            if (text.isBlank()) {
                log.warn("Gemini returned empty candidate text");
                return Optional.empty();
            }

            RoadmapAiPlan plan = objectMapper.readValue(text, RoadmapAiPlan.class);
            if (plan == null || plan.topics() == null || plan.topics().isEmpty()) {
                log.warn("Gemini returned empty roadmap topics");
                return Optional.empty();
            }

            Map<String, Object> rawPayload = objectMapper.readValue(text, new TypeReference<>() {});
            return Optional.of(new AiGenerationResult(model, plan, rawPayload));
        } catch (Exception ex) {
            log.warn("Gemini roadmap generation failed ({}); falling back to deterministic builder", ex.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public List<GeneratedPracticeMcq> generatePracticeMcqs(
            String topicName, String technologyName, String taskFocus, int count) {
        if (apiKey.isBlank()) {
            return List.of();
        }
        try {
            log.info("Calling Gemini API ({}) for practice MCQs (topic={})", model, topicName);
            String prompt =
                    """
                    Generate %d fresh, practical multiple-choice practice questions for a software engineering student.
                    Technology: %s
                    Topic: %s
                    Focus: %s

                    Rules:
                    - Make questions distinct, conceptual/applied, and avoid trivial definitions.
                    - Each question must have exactly 4 options with ids "A", "B", "C", "D".
                    - Set correctOptionId to one of "A", "B", "C", "D".
                    - Include a concise 1-2 sentence explanation for the correct answer.
                    """
                            .formatted(count, technologyName, topicName, taskFocus != null ? taskFocus : topicName);

            Map<String, Object> requestBody = Map.of(
                    "contents",
                    List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                    "generationConfig",
                    Map.of(
                            "temperature",
                            0.7,
                            "responseMimeType",
                            "application/json",
                            "responseSchema",
                            buildMcqSchema()));

            String url = String.format("%s/%s:generateContent?key=%s", baseUrl, model, apiKey);
            String responseJson = restClient
                    .post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            if (responseJson == null || responseJson.isBlank()) {
                return List.of();
            }

            JsonNode root = objectMapper.readTree(responseJson);
            String text = root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asText("");
            if (text.isBlank()) {
                return List.of();
            }

            JsonNode parsed = objectMapper.readTree(text).path("questions");
            if (!parsed.isArray()) {
                return List.of();
            }

            List<GeneratedPracticeMcq> result = new java.util.ArrayList<>();
            for (JsonNode qNode : parsed) {
                String qText = qNode.path("questionText").asText("");
                String correctId = qNode.path("correctOptionId").asText("A");
                String explanation = qNode.path("explanation").asText("");
                List<McqOption> opts = new java.util.ArrayList<>();
                for (JsonNode oNode : qNode.path("options")) {
                    opts.add(new McqOption(
                            oNode.path("id").asText(""), oNode.path("text").asText("")));
                }
                if (!qText.isBlank() && opts.size() == 4) {
                    result.add(new GeneratedPracticeMcq(qText, opts, correctId, explanation));
                }
            }
            return result;
        } catch (Exception ex) {
            log.warn("Gemini practice MCQ generation failed ({}); falling back to DB pool", ex.getMessage());
            return List.of();
        }
    }

    private Map<String, Object> buildMcqSchema() {
        Map<String, Object> optionSchema = Map.of(
                "type",
                "OBJECT",
                "properties",
                Map.of("id", Map.of("type", "STRING"), "text", Map.of("type", "STRING")),
                "required",
                List.of("id", "text"));

        Map<String, Object> questionProps = new LinkedHashMap<>();
        questionProps.put("questionText", Map.of("type", "STRING"));
        questionProps.put("options", Map.of("type", "ARRAY", "items", optionSchema));
        questionProps.put("correctOptionId", Map.of("type", "STRING", "enum", List.of("A", "B", "C", "D")));
        questionProps.put("explanation", Map.of("type", "STRING"));

        Map<String, Object> questionSchema = Map.of(
                "type",
                "OBJECT",
                "properties",
                questionProps,
                "required",
                List.of("questionText", "options", "correctOptionId", "explanation"));

        return Map.of(
                "type",
                "OBJECT",
                "properties",
                Map.of("questions", Map.of("type", "ARRAY", "items", questionSchema)),
                "required",
                List.of("questions"));
    }

    @Override
    public Optional<GeneratedPracticeCoding> generatePracticeCoding(
            String topicName, String technologyName, String taskFocus, List<String> excludedTitles) {
        if (apiKey.isBlank()) {
            return Optional.empty();
        }
        try {
            log.info("Calling Gemini API ({}) for practice coding (topic={})", model, topicName);
            String excluded =
                    (excludedTitles == null || excludedTitles.isEmpty()) ? "None" : String.join(", ", excludedTitles);
            String prompt =
                    """
                    Create 1 practical, LeetCode function-return style stepping-stone coding practice problem for a software engineering student.
                    Technology: %s
                    Topic: %s
                    Focus: %s
                    Do NOT repeat or copy any of these previously failed problems: %s

                    RULES:
                    1. Align the problem title and problemStatement directly with Focus so the student practices the exact skill described on their task card.
                    2. Difficulty should be EASY or MEDIUM and focus on imperative/algorithmic problem-solving (arrays, strings, hash maps, loops, two pointers, recursion, etc.). Do NOT generate Java Stream API / stream-pipeline questions.
                    3. Use LeetCode function-return style (NOT STDIN/STDOUT boilerplate in starterCode):
                       - starterCode.python: clean Python function signature with type hints and `pass` (NO input() or print()).
                       - starterCode.javascript: clean JS function signature (NO fs.readFileSync or console.log()).
                       - starterCode.java: `class Solution { public <ReturnType> <methodName>(...) { ... } }` (NO Scanner, NO System.out.println, NO `public class Main`).
                    4. Provide driverCode for python, javascript, and java. Each driverCode value MUST contain the exact literal placeholder `{{USER_CODE}}`, read raw stdin (`sys.stdin.read()` / `fs.readFileSync(0,'utf8')` / `java.util.Scanner`), parse inputData, call the starterCode function/method, and print the exact expectedOutput to stdout.
                       - For driverCode.java, include `import java.util.*;`, then `{{USER_CODE}}`, then `public class Main { public static void main(String[] args) { ... } }` calling `new Solution().<methodName>(...)`.
                    5. Provide referenceSolutionPython containing ONLY the completed Python function matching starterCode.python's exact signature (no stdin reading, no print). It will be combined with driverCode.python via `{{USER_CODE}}` to verify all test cases.
                    6. Provide exactly 3 sampleTestCases and 3 hiddenTestCases (edge cases like empty/min/max/duplicates). Use clean, unambiguous whitespace/newline-delimited raw stdin in `inputData` (parsed identically by all 3 `driverCode` harnesses) and exact `expectedOutput` (no extra surrounding quotes or trailing whitespace). Every expectedOutput MUST match what driverCode.python + referenceSolutionPython prints to stdout for that inputData.
                    """
                            .formatted(technologyName, topicName, taskFocus != null ? taskFocus : topicName, excluded);

            Map<String, Object> requestBody = Map.of(
                    "contents",
                    List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                    "generationConfig",
                    Map.of(
                            "temperature",
                            0.5,
                            "responseMimeType",
                            "application/json",
                            "responseSchema",
                            buildCodingSchema()));

            String url = String.format("%s/%s:generateContent?key=%s", baseUrl, model, apiKey);
            String responseJson = restClient
                    .post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            if (responseJson == null || responseJson.isBlank()) {
                return Optional.empty();
            }

            JsonNode root = objectMapper.readTree(responseJson);
            String text = root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asText("");
            if (text.isBlank()) {
                return Optional.empty();
            }

            GeneratedPracticeCoding coding = objectMapper.readValue(text, GeneratedPracticeCoding.class);
            if (coding == null
                    || coding.referenceSolutionPython() == null
                    || coding.referenceSolutionPython().isBlank()
                    || coding.driverCode() == null
                    || coding.driverCode().get("python") == null
                    || !coding.driverCode().get("python").contains("{{USER_CODE}}")
                    || coding.sampleTestCases() == null
                    || coding.hiddenTestCases() == null) {
                return Optional.empty();
            }
            return Optional.of(coding);
        } catch (Exception ex) {
            log.warn("Gemini practice coding generation failed ({}); falling back to DB problem", ex.getMessage());
            return Optional.empty();
        }
    }

    private Map<String, Object> buildCodingSchema() {
        Map<String, Object> testCaseSchema = Map.of(
                "type",
                "OBJECT",
                "properties",
                Map.of(
                        "inputData", Map.of("type", "STRING"),
                        "expectedOutput", Map.of("type", "STRING")),
                "required",
                List.of("inputData", "expectedOutput"));

        Map<String, Object> starterSchema = Map.of(
                "type",
                "OBJECT",
                "properties",
                Map.of(
                        "python", Map.of("type", "STRING"),
                        "javascript", Map.of("type", "STRING"),
                        "java", Map.of("type", "STRING")),
                "required",
                List.of("python", "javascript", "java"));

        Map<String, Object> props = new LinkedHashMap<>();
        props.put("title", Map.of("type", "STRING"));
        props.put("difficulty", Map.of("type", "STRING", "enum", List.of("EASY", "MEDIUM")));
        props.put("problemStatement", Map.of("type", "STRING"));
        props.put("inputFormat", Map.of("type", "STRING"));
        props.put("outputFormat", Map.of("type", "STRING"));
        props.put("constraints", Map.of("type", "STRING"));
        props.put("starterCode", starterSchema);
        props.put("driverCode", starterSchema);
        props.put("referenceSolutionPython", Map.of("type", "STRING"));
        props.put("sampleTestCases", Map.of("type", "ARRAY", "items", testCaseSchema));
        props.put("hiddenTestCases", Map.of("type", "ARRAY", "items", testCaseSchema));

        return Map.of(
                "type",
                "OBJECT",
                "properties",
                props,
                "required",
                List.of(
                        "title",
                        "difficulty",
                        "problemStatement",
                        "inputFormat",
                        "outputFormat",
                        "constraints",
                        "starterCode",
                        "driverCode",
                        "referenceSolutionPython",
                        "sampleTestCases",
                        "hiddenTestCases"));
    }

    private String buildPrompt(RoadmapGenerationInput input) throws Exception {
        String inputJson = objectMapper.writeValueAsString(input);
        return """
                You are an expert technical career mentor for software engineering students.
                Create a personalized learning roadmap strictly based on the student's assessment data below.

                RULES:
                1. Order topics from most urgent to least urgent: WEAK topics first (priority HIGH), then UNASSESSED or AVERAGE topics (priority MEDIUM), then STRONG topics if any review is useful (priority LOW).
                2. Every topicId MUST come strictly from input.topicSignals.
                3. For each topic, generate 2 to 4 concrete tasks using ONLY taskType values: READING_RESOURCE, MCQ_PRACTICE, CODING_CHALLENGE.
                4. STRICT CODING_CHALLENGE ELIGIBILITY:
                   - ONLY create CODING_CHALLENGE tasks for actual programming, language-fundamentals, or algorithmic/data-structure topics (e.g., Core Java, Python, JavaScript, Data Structures, Algorithms, Arrays, Strings, Hash Tables, Sorting, Recursion, Trees, Graphs) OR topics present in input.codingFailures.
                   - NEVER create CODING_CHALLENGE tasks for framework configuration, architecture, DevOps, or theory topics (e.g., Spring Bean Configuration, Dependency Injection, REST Semantics, HTTP/API Theory, SQL Theory, Git, Docker, HTML/CSS, JUnit/Mockito, Java Streams). Use ONLY READING_RESOURCE and MCQ_PRACTICE for those topics.
                   - When CODING_CHALLENGE is eligible:
                     - NEVER re-assign or repeat any problem from input.codingFailures (do NOT create "Fix <failed problem>" tasks and do NOT use a failed codingId).
                     - Create 2 progressive stepping-stone CODING_CHALLENGE tasks per weak/failed coding topic: (a) a Foundational Warm-Up teaching the missing prerequisite sub-skill, and (b) a Pattern Transfer problem using the same technique on a fresh LeetCode-style problem (avoiding Java Streams).
                     - Set codingId to a DIFFERENT unseen problem from input.availableCodingProblems if one matches, or set codingId to null so the practice IDE generates a fresh stepping-stone problem.
                5. When taskType is READING_RESOURCE, set resourceUrl to a matching url from input.availableResources for that topicId if present (or null if none exists).
                6. Address each coding failure's failureCategory, language, stderrSummary, and codeSnippet in task titles and descriptions:
                   - UNATTEMPTED: guided concept walkthrough + simpler warm-up coding challenge before pattern transfer.
                   - SYNTAX_OR_COMPILE / RUNTIME_CRASH: language syntax, I/O parsing, and null/bounds safety in the student's language.
                   - LOGIC_ZERO_PASS: step-by-step algorithm breakdown and foundational problem-solving drills.
                   - EDGE_CASES_PARTIAL: boundary testing (empty inputs, duplicates, negative/max bounds).
                   - TIME_COMPLEXITY: Big-O optimization and data structures (e.g., HashMap, Two Pointers, Sliding Window) to eliminate Time Limit Exceeded.
                7. Also address missed MCQ concepts and write an encouraging 2-3 sentence summary explaining the student's top priorities.

                STUDENT ASSESSMENT DATA:
                %s
                """
                .formatted(inputJson);
    }

    private Map<String, Object> buildResponseSchema() {
        Map<String, Object> taskProps = new LinkedHashMap<>();
        taskProps.put(
                "taskType",
                Map.of("type", "STRING", "enum", List.of("READING_RESOURCE", "MCQ_PRACTICE", "CODING_CHALLENGE")));
        taskProps.put("title", Map.of("type", "STRING"));
        taskProps.put("description", Map.of("type", "STRING"));
        taskProps.put("targetScorePercentage", Map.of("type", "INTEGER"));
        taskProps.put("mcqQuestionsCount", Map.of("type", "INTEGER"));
        taskProps.put("codingId", Map.of("type", "INTEGER", "nullable", true));
        taskProps.put("resourceUrl", Map.of("type", "STRING", "nullable", true));

        Map<String, Object> taskSchema = Map.of(
                "type",
                "OBJECT",
                "properties",
                taskProps,
                "required",
                List.of("taskType", "title", "description", "targetScorePercentage"));

        Map<String, Object> topicProps = new LinkedHashMap<>();
        topicProps.put("topicId", Map.of("type", "INTEGER"));
        topicProps.put("sequenceOrder", Map.of("type", "INTEGER"));
        topicProps.put("priority", Map.of("type", "STRING", "enum", List.of("HIGH", "MEDIUM", "LOW")));
        topicProps.put("tasks", Map.of("type", "ARRAY", "items", taskSchema));

        Map<String, Object> topicSchema = Map.of(
                "type",
                "OBJECT",
                "properties",
                topicProps,
                "required",
                List.of("topicId", "sequenceOrder", "priority", "tasks"));

        return Map.of(
                "type",
                "OBJECT",
                "properties",
                Map.of(
                        "summary", Map.of("type", "STRING"),
                        "topics", Map.of("type", "ARRAY", "items", topicSchema)),
                "required",
                List.of("summary", "topics"));
    }
}
