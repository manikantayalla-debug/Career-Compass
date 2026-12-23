# Frontend Documentation

React `18.3` + Vite `5.4` SPA with React Router v6, Monaco Editor, and custom portal CSS (`src/index.css`, `src/styles/portal.css`).

---

## 1. Routes & Pages (`src/App.jsx`)

| Route | Guard | Page Component | Status |
| :--- | :--- | :--- | :--- |
| `/login` | Public | `Login.jsx` | ✅ Live (`/api/auth/login`) |
| `/register` | Public | `Register.jsx` | ✅ Live (`/api/auth/register`) |
| `/career-selection` | `ProtectedRoute` | `CareerSelection.jsx` | ✅ Live (`/api/careers`, `/api/careers/selection`) |
| `/` (and `/dashboard`) | `RequireOnboarding` | `Dashboard.jsx` | ✅ Live (`/api/dashboard`, `/api/careers/selection`) |
| `/assessment/mcq` | `RequireOnboarding` | `BaselineMcqAssessment.jsx` | ✅ Live (`/api/assessments/*`) |
| `/assessment/coding` | `RequireOnboarding` | `CodingAssessment.jsx` | ✅ Live (`/api/coding/*`) |
| `/skill-gap` | `RequireOnboarding` | `SkillGap.jsx` | ✅ Live (`/api/skill-gaps`) |
| `/learning` | `RequireOnboarding` | `LearningPractice.jsx` | 🔜 Mock UI (`mockData.js`) — Module 6 |
| `/reassessment` | `RequireOnboarding` | `Reassessment.jsx` | 🔜 Mock UI (`mockData.js`) — Module 7 |
| `/results` | `RequireOnboarding` | `ResultsProgress.jsx` | 🔜 Mock UI (`mockData.js`) — Module 7 |
| `/admin` | `RequireOnboarding` | `AdminDashboard.jsx` | 🔜 Mock UI (`mockData.js`) — Module 7 |
| `/admin/content` | `RequireOnboarding` | `AdminContent.jsx` | 🔜 Mock UI (`mockData.js`) — Module 7 |
| `/admin/reports` | `RequireOnboarding` | `AdminReports.jsx` | 🔜 Mock UI (`mockData.js`) — Module 7 |

### Route Guards
- `ProtectedRoute` — Requires `cc_token` in `localStorage`; otherwise redirects to `/login`.
- `RequireOnboarding` — Requires both `cc_token` and `cc_onboarding_complete === 'true'`; otherwise redirects to `/career-selection`.

---

## 2. Key Implemented Features

### Career & Technology Selection (`CareerSelection.jsx`)
- Fetches available career tracks and existing selection.
- Lets students pick a target career and one or more technologies, then saves via `PUT /api/careers/selection` and navigates to `/assessment/mcq`.

### Proctored MCQ Assessment (`BaselineMcqAssessment.jsx` + `src/hooks/useProctoring.js`)
- Pre-start briefing card; clicking **Start MCQ Assessment** requests screen sharing and enters fullscreen before starting the 20-minute timer.
- `useProctoring` monitors fullscreen exits (10-second red warning countdown before auto-submit), window blur/tab switches, and logs strikes to `POST /api/assessments/{id}/violations`.
- Saves answers incrementally (`PUT /api/assessments/{id}/answers`) and on completion displays MCQ score with a break prompt and button to launch `/assessment/coding`.

### Split-Pane Coding IDE (`CodingAssessment.jsx`)
- Uses `@monaco-editor/react` with language switching (`python`, `javascript`, `java`) and starter code templates.
- Shows problem description, constraints, and at least 3 visible sample test cases.
- Highlights accepted/attempted problems in the problem switcher.
- **Run Code** tests sample cases (`POST /api/coding/{id}/run`); **Submit** grades against sample + hidden test cases (`POST /api/coding/{id}/submit`).
- Includes confirmation modal before exiting and the same fullscreen/proctoring safeguards.

### Live Dashboard & Skill Gap Analysis (`Dashboard.jsx`, `SkillGap.jsx`)
- `Dashboard.jsx` displays selected career, technologies, assessment status/scores, readiness score, skills-to-improve count, learning journey stage progress, and top gaps from `GET /api/dashboard`.
- `SkillGap.jsx` displays readiness summary and topic-by-topic breakdown (`WEAK`, `AVERAGE`, `STRONG`) with target vs current percentages from `GET /api/skill-gaps`.

---

## 3. Shared Components (`src/components/`)

- `PortalLayout.jsx`, `PortalHeader.jsx` — Student & Admin navigation shell and header.
- `AssessmentTopbar.jsx` — Proctored assessment header with timer and strike counter.
- `AuthLayout.jsx`, `HeroPanel.jsx`, `Roadmap.jsx` — Login/Register layout and animated SVG journey illustration.
- `StatCard.jsx`, `ProgressBar.jsx`, `StatusBadge.jsx`, `Icons.jsx` — Reusable UI primitives.

---

## 4. Development & Verification Scripts

Run inside `frontend/`:

```powershell
# Start Vite dev server (proxies /api -> http://localhost:8080)
npm run dev

# Format source files with Prettier
npm run format

# Run ESLint
npm run lint

# Build production bundle
npm run build
```
