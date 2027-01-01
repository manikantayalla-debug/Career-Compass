# 🧭 Career Compass

An AI-driven technical assessment and personalized career readiness platform developed as a Capstone Project for **FY MCA (2026–2028), MES's Institute of Management & Career Courses (IMCC), Pune**.

---

## 📌 About the Project

**Career Compass** evaluates students' technical readiness for industry roles through:

- **Career & Technology Onboarding** — Students choose a target career track and technologies.
- **MCQ & Coding Assessments** — Timed MCQ & LeetCode-style Coding rounds (configurable `5–180` min limits) powered by Monaco Editor and a local Piston Docker sandbox (`Python 3.10`, `JavaScript 18`, `Java 15`).
- **Anti-Cheat Proctoring** — Fullscreen & entire-screen share enforcement with a 10-second rejoin countdown, tab-switch / blur detection, strike counter, violation logging, and delayed monitor snapshot capture.
- **Skill Gap & Readiness Scoring** — Deterministic topic-level evaluation (`40%` MCQ + `60%` Coding) classifying topics as `WEAK`, `AVERAGE`, or `STRONG`, and computing overall readiness (`READY`, `ALMOST_READY`, `NOT_READY`), gated until both MCQ and Coding finish.
- **Personalized Learning Roadmaps & Practice** — Gemini AI-synthesized study plans, stepping-stone coding practice tasks, MCQ drills, and task completion tracking.
- **Reassessment, Progress & Admin Portal** — Roadmap-gated reassessment flow, attempt history & score deltas, admin question bank & time-limit management, student detail drill-down, proctoring snapshot viewer, and student reset/delete controls.

---

## 🛠️ Tech Stack

- **Frontend:** React 18, Vite 5, React Router v6, Monaco Editor (`@monaco-editor/react`), Custom CSS (`portal.css`)
- **Backend:** Spring Boot 4.1.3, Java 21, Spring Data JPA (`ddl-auto=validate`), Spring Security (JWT)
- **Database:** PostgreSQL 15+
- **Code Execution Sandbox:** Piston (Docker, `http://localhost:2000`)

---

## 📦 Module Status

| Module | Scope | Status |
| :--- | :--- | :--- |
| **1. Auth & Security** | JWT registration/login, role-based access, `/api/auth/me` | ✅ Implemented |
| **2. Career Onboarding** | Career tracks, technologies, student selection persistence | ✅ Implemented |
| **3. MCQ Assessment & Proctoring** | Timed MCQ round, anti-cheat strikes, screen-share & fullscreen guard | ✅ Implemented |
| **4. Coding Assessment** | Split-pane Monaco IDE, sample & hidden test cases via Piston | ✅ Implemented |
| **5. Skill Gap & Live Dashboard** | `skill_gaps` & `readiness_results` scoring, live Dashboard & Skill Gap UI | ✅ Implemented |
| **6. Personalized Roadmap** | AI-generated study roadmap, stepping-stone coding tasks, MCQ drills | ✅ Implemented |
| **7. Practice, Reassessment & Admin** | Reassessment gating, progress tracking, admin CRUD, reports, snapshots & student reset/delete | ✅ Implemented |

---

## 📚 Detailed Documentation

- **[Backend Documentation](docs/backend.md)** — Package architecture, REST API endpoints, Piston sandbox setup, Skill Gap formulas, and Maven commands.
- **[Frontend Documentation](docs/frontend.md)** — Routing, pages, proctoring hook (`useProctoring`), Monaco coding IDE, and Vite scripts.

---

## 🚀 Quick Start (Local Development)

### 1. Prerequisites
- **Java 21** & Maven Wrapper (`backend/mvnw.cmd`)
- **Node.js 18+** & npm
- **PostgreSQL** with the Career Compass schema and seed data loaded
- **Docker Desktop** running the Piston container on port `2000` (required for Coding Assessment)

### 2. Start Backend
```powershell
cd backend
.\mvnw.cmd clean spring-boot:run
```
Backend runs on `http://localhost:8080`.

### 3. Start Frontend
```powershell
cd frontend
npm install
npm run dev
```
Frontend runs on `http://localhost:5173` (with `/api` proxied to `http://localhost:8080`).
