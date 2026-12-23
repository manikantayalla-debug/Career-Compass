# Backend Documentation

Spring Boot `4.1.3` (Java `21`) REST API backed by PostgreSQL (`spring.jpa.hibernate.ddl-auto=validate`) and JWT authentication.

---

## 1. Package Structure (`com.careercompass`)

| Package | Responsibility | Key Classes |
| :--- | :--- | :--- |
| `auth` | Registration, login, current user profile | `AuthController`, `AuthService` |
| `user` | User account entity & roles (`STUDENT`, `ADMIN`) | `User`, `Role`, `UserRepository` |
| `career` | Career tracks, technologies, skills, topics, student selection | `CareerController`, `CareerService`, `CareerDataSeeder`, `Career`, `Technology`, `Skill`, `Topic`, `UserCareerProfile`, `UserTargetTechnology` |
| `assessment` | Baseline MCQ sessions, answer saving, violation logging, scoring | `AssessmentController`, `AssessmentService`, `Assessment`, `AssessmentQuestion`, `McqQuestion`, `McqResponse`, `AssessmentViolation` |
| `coding` | Coding problems, test cases, Piston execution & submission grading | `CodingController`, `CodingService`, `PistonCodeExecutionClient`, `CodingQuestion`, `TestCase`, `CodingSubmission` |
| `skillgap` | Topic-level skill gap computation, readiness scoring, dashboard aggregation | `SkillGapController`, `SkillGapService`, `SkillGap`, `ReadinessResult`, `PerformanceLevel`, `ReadinessStatus` |
| `security` & `config` | JWT token generation/validation, Spring Security filter chain | `JwtService`, `JwtAuthenticationFilter`, `CustomUserDetailsService`, `SecurityConfig` |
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
- `POST /api/assessments/start` — Start or resume an `IN_PROGRESS` baseline MCQ assessment (20-minute timer, career/technology-scoped questions).
- `PUT /api/assessments/{assessmentId}/answers` — Save or update an MCQ answer during an active session.
- `POST /api/assessments/{assessmentId}/violations` — Log a proctoring violation (increment strike count; auto-submits on threshold).
- `POST /api/assessments/{assessmentId}/submit` — Finalize MCQ assessment, compute `mcq_score`, and trigger `SkillGapService.recomputeForAssessment(...)`.
- `GET /api/assessments/latest` — Return summary of the student's latest assessment.
- `GET /api/assessments/{assessmentId}/result` — Return detailed assessment score and technology breakdown.

### Coding Assessment (`/api/coding`)
- `POST /api/coding/start` — Start or resume the coding stage for the student's baseline assessment; assigns problems (scoped to selected technologies, falling back to career technologies, then all active problems) and returns starter code + sample test cases.
- `POST /api/coding/{assessmentId}/run` — Execute code against visible **sample** test cases via Piston (does not finalize problem).
- `POST /api/coding/{assessmentId}/submit` — Execute code against **all** test cases (sample + hidden) via Piston, persist `coding_submissions`, and mark problem accepted/attempted.
- `POST /api/coding/{assessmentId}/finish` — Finalize the coding stage, compute `coding_score`, and trigger `SkillGapService.recomputeForAssessment(...)`.

### Skill Gaps & Dashboard (`/api`)
- `GET /api/skill-gaps` — Return the student's latest computed topic-by-topic `SkillGapSummaryResponse` (`gaps`, `readinessScore`, `readinessStatus`, `weakCount`, `averageCount`, `strongCount`).
- `GET /api/dashboard` — Return aggregated `DashboardResponse` for the student's live Dashboard (career, technologies, assessment status/scores, readiness, top skill gaps).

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
- Auto-recomputed whenever MCQ is finalized (`AssessmentService`) or Coding finishes (`CodingService`).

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
