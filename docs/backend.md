# Backend Documentation

Spring Boot `4.1.3` (Java `21`) REST API backed by PostgreSQL (`spring.jpa.hibernate.ddl-auto=validate`) and JWT authentication.

---

## 1. Package Structure (`com.careercompass`)

| Package | Responsibility | Key Classes |
| :--- | :--- | :--- |
| `auth` | Registration, login, current user profile | `AuthController`, `AuthService` |
| `user` | User account entity & roles (`STUDENT`, `ADMIN`) | `User`, `Role`, `UserRepository` |
| `career` | Career tracks, technologies, skills, topics, student selection | `CareerController`, `CareerService`, `CareerDataSeeder`, `Career`, `Technology`, `Skill`, `Topic`, `UserCareerProfile`, `UserTargetTechnology` |
| `assessment` | MCQ sessions, configurable time limits, answer saving, violation logging, scoring | `AssessmentController`, `AssessmentService`, `AssessmentSettingsService`, `Assessment`, `AssessmentQuestion`, `McqQuestion`, `McqResponse`, `AssessmentViolation` |
| `coding` | Coding problems, test cases, status/locking, Piston execution & grading | `CodingController`, `CodingService`, `PistonCodeExecutionClient`, `CodingQuestion`, `TestCase`, `CodingSubmission` |
| `skillgap` | Topic-level skill gap computation, readiness scoring, dashboard aggregation | `SkillGapController`, `SkillGapService`, `SkillGap`, `ReadinessResult`, `PerformanceLevel`, `ReadinessStatus` |
| `roadmap` | AI-generated study roadmaps, stepping-stone coding tasks, MCQ drills & practice progress | `RoadmapController`, `RoadmapService`, `GeminiRoadmapAiClient`, `Roadmap`, `RoadmapTopic`, `RoadmapTask`, `PracticeProgress`, `LearningResource` |
| `progress` | Attempt history, topic progress deltas, reassessment eligibility gating | `ProgressController`, `ProgressService` |
| `admin` | Admin dashboard, MCQ/Coding CRUD, time limits, student reports, detail drill-down, reset/delete | `AdminController`, `AdminService` |
| `security` & `config` | JWT authentication, rate limiting, caching, DB index initialization, Spring Security | `JwtService`, `JwtAuthenticationFilter`, `RateLimitFilter`, `CustomUserDetailsService`, `SecurityConfig`, `CacheConfig`, `DatabaseIndexInitializer` |
| `common/exception` | Standardized API error responses | `GlobalExceptionHandler`, `ApiError`, `ResourceNotFoundException`, `DuplicateResourceException`, `SandboxUnavailableException` |

---

## 2. Implemented REST Endpoints

### Authentication (`/api/auth`)
- `POST /api/auth/register` — Register a new student account and return JWT + user summary.
- `POST /api/auth/login` — Authenticate credentials and return JWT + user summary.
- `GET /api/auth/me` — Return the authenticated user's profile.

### Careers & Onboarding (`/api/careers`)
- `GET /api/careers` — List all career tracks with their associated technologies.
- `GET /api/careers/selection` — Return the student's saved career, selected technologies, and `onboardingComplete` flag.
- `PUT /api/careers/selection` — Save/update the student's target career and selected technologies.

### MCQ Assessment (`/api/assessments`)
- `POST /api/assessments/start` — Start or resume an `IN_PROGRESS` MCQ assessment (baseline or reassessment, using configured time limit, career/technology-scoped questions).
- `PUT /api/assessments/{assessmentId}/answers` — Save or update an MCQ answer during an active session.
- `POST /api/assessments/{assessmentId}/violations` — Log a proctoring violation + optional WebP snapshot (increment strike count; auto-submits on threshold).
- `POST /api/assessments/{assessmentId}/submit` — Finalize MCQ assessment, compute `mcq_score`, and trigger `SkillGapService.recomputeForAssessment(...)`.
- `GET /api/assessments/latest` — Return summary of the student's latest assessment.
- `GET /api/assessments/{assessmentId}/result` — Return detailed assessment score and technology breakdown.

### Coding Assessment (`/api/coding`)
- `GET /api/coding/status` — Return `mcqCompleted`, `codingCompleted`, `codingInProgress`, and `codingScore` for gating/locking the coding stage.
- `POST /api/coding/start` — Start or resume the coding stage (blocked if MCQ is incomplete or coding is already submitted); assigns problems and returns starter code + sample test cases.
- `POST /api/coding/{assessmentId}/run` — Execute code against visible **sample** test cases via Piston (does not finalize problem).
- `POST /api/coding/{assessmentId}/submit` — Execute code against **all** test cases (sample + hidden) via Piston, persist `coding_submissions`, and mark problem accepted/attempted.
- `POST /api/coding/{assessmentId}/finish` — Finalize the coding stage, compute `coding_score`, and trigger `SkillGapService.recomputeForAssessment(...)`.

### Skill Gaps & Dashboard (`/api`)
- `GET /api/skill-gaps` — Return the student's latest computed topic-by-topic `SkillGapSummaryResponse` (gated until both MCQ and Coding finish).
- `GET /api/dashboard` — Return aggregated `DashboardResponse` for the student's live Dashboard (career, technologies, assessment status/scores, readiness, top skill gaps).

### Personalized Roadmap & Practice (`/api/roadmap`)
- `GET /api/roadmap` — Return the student's active AI-generated roadmap, topics, tasks, and completion progress (gated until assessment completion).
- `POST /api/roadmap/generate` — Generate a personalized roadmap via `GeminiRoadmapAiClient`, excluding failed assessment coding problem IDs/titles in favor of stepping-stone tasks.
- `PATCH /api/roadmap/tasks/{taskId}/toggle` — Toggle completion state of a roadmap task.
- `GET /api/roadmap/tasks/{taskId}/mcqs` & `POST /api/roadmap/tasks/{taskId}/mcqs/submit` — Fetch and grade topic-level practice MCQ drills.
- `GET /api/roadmap/tasks/{taskId}/coding`, `POST /api/roadmap/tasks/{taskId}/coding/run`, & `POST /api/roadmap/tasks/{taskId}/coding/submit` — Load, run, and submit stepping-stone coding practice tasks via Piston.

### Progress & Reassessment (`/api/progress`)
- `GET /api/progress/reassessment-eligibility` — Check whether baseline is completed and active roadmap tasks are finished before unlocking reassessment.
- `GET /api/progress/results` — Return baseline/latest/delta scores, overall readiness, completed attempts, and topic-level progress.

### Admin Portal (`/api/admin` — requires `ROLE_ADMIN`)
- `GET /api/admin/dashboard` — Return active student count, career track count, average readiness, assessments taken, and recent activity.
- `GET /api/admin/content` — Return topics, MCQ questions, and Coding questions with test cases.
- `GET /api/admin/settings/time-limits` & `PUT /api/admin/settings/time-limits` — Get or update MCQ & Coding durations (`5–180` minutes, persisted to `config/assessment-settings.properties`).
- `POST /api/admin/questions/mcq`, `PUT /api/admin/questions/mcq/{questionId}`, `PATCH /api/admin/questions/mcq/{questionId}/toggle` — Create, edit, and enable/disable MCQ questions.
- `POST /api/admin/questions/coding`, `PUT /api/admin/questions/coding/{codingId}`, `PATCH /api/admin/questions/coding/{codingId}/toggle` — Create, edit, and enable/disable Coding questions.
- `GET /api/admin/reports` — Return completed student readiness reports and recent proctoring violations (with snapshots).
- `GET /api/admin/users` & `GET /api/admin/users/{userId}` — List all students and fetch a student's full detail view (scores, roadmap progress, attempts, topic skill gaps, and violation history).
- `POST /api/admin/users/{userId}/reset` & `DELETE /api/admin/users/{userId}` — Reset a student's onboarding/assessments/roadmaps while keeping their account, or permanently delete a student account.

---

## 3. Skill Gap & Readiness Scoring (`SkillGapService`)

- **Topic Performance Formula:**
  - When a topic has both MCQ and Coding activity: **`40%` MCQ accuracy + `60%` Coding test-case pass percentage**.
  - When only one modality is present for a topic, that modality accounts for `100%`.
- **Performance Levels (`PerformanceLevel`):**
  - `WEAK`: `< 50%`
  - `AVERAGE`: `50% – 74.99%`
  - `STRONG`: `>= 75%`
- **Overall Readiness (`ReadinessStatus`):**
  - Average across evaluated topics -> `READY` (`>= 75%`), `ALMOST_READY` (`50% – 74.99%`), `NOT_READY` (`< 50%`).
- Auto-recomputed whenever MCQ is finalized (`AssessmentService`) or Coding finishes (`CodingService`), and downstream `SkillGapService` / `RoadmapService` / `ProgressService` endpoints stay gated until both MCQ and Coding stages are complete.

---

## 4. Piston Sandbox Integration

`PistonCodeExecutionClient` sends execution requests to `http://localhost:2000/api/v2/execute` (Python `3.10.0`, JavaScript `18.15.0`, Java `15.0.2`).
- Supports `FUNCTION_RETURN` (LeetCode-style wrapper harness) and `STDIN_STDOUT` evaluation modes.
- Maps runtime errors, syntax errors, timeouts (`TIME_LIMIT_EXCEEDED`), and sandbox signal failures (`SIGKILL` / `SIGABRT`) into user-friendly diagnostics.

---

## 5. Build, Format & Test Commands

Run inside `backend/`:

```powershell
# Format Java code (Spotless)
.\mvnw.cmd spotless:apply
.\mvnw.cmd spotless:check

# Run unit tests
.\mvnw.cmd clean test "-Dtest=*Test"

# Clean build & start Spring Boot
.\mvnw.cmd clean spring-boot:run
```
