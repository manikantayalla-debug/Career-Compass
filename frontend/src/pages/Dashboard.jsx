import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'

import statCareerIcon from '../assets/icons/stat-career.svg'
import statAssessmentIcon from '../assets/icons/stat-assessment.svg'
import statSkillsIcon from '../assets/icons/stat-skills.svg'
import statRoadmapIcon from '../assets/icons/stat-roadmap.svg'
import checkWhiteIcon from '../assets/icons/check-white.svg'
import topicJsIcon from '../assets/icons/topic-js.svg'

export default function Dashboard() {
  const navigate = useNavigate()
  const [dashboard, setDashboard] = useState(null)
  const [eligibility, setEligibility] = useState(null)

  const storedUser = (() => {
    try {
      return JSON.parse(localStorage.getItem('cc_user') || 'null')
    } catch {
      return null
    }
  })()

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    let cancelled = false
    const headers = { Authorization: `Bearer ${token}` }

    Promise.all([
      fetch('/api/careers/selection', { headers }),
      fetch('/api/dashboard', { headers }),
      fetch('/api/progress/reassessment-eligibility', { headers }).catch(
        () => null
      ),
    ])
      .then(async ([selectionRes, dashRes, eligRes]) => {
        if (
          selectionRes.status === 401 ||
          dashRes.status === 401 ||
          eligRes?.status === 401
        ) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          localStorage.removeItem('cc_onboarding_complete')
          navigate('/login', { replace: true })
          return
        }

        if (selectionRes.ok) {
          const sel = await selectionRes.json()
          if (!cancelled && !sel.onboardingComplete) {
            localStorage.setItem('cc_onboarding_complete', 'false')
            navigate('/career-selection', { replace: true })
            return
          }
          localStorage.setItem('cc_onboarding_complete', 'true')
        }
        if (dashRes.ok) {
          const payload = await dashRes.json()
          if (!cancelled) setDashboard(payload)
        }
        if (eligRes?.ok) {
          const eligPayload = await eligRes.json()
          if (!cancelled) setEligibility(eligPayload)
        }
      })
      .catch(() => {})

    return () => {
      cancelled = true
    }
  }, [navigate])

  const studentName =
    dashboard?.studentName || storedUser?.fullName || 'Student'
  const careerName = dashboard?.careerName || 'Not selected'
  const selectedTechsText =
    dashboard?.selectedTechnologies?.join(', ') || 'Your chosen technologies'

  const hasCompletedAssessment =
    dashboard?.hasAssessment && dashboard?.assessmentStatus !== 'IN_PROGRESS'

  const assessmentValue = !dashboard?.hasAssessment
    ? 'Not Started'
    : dashboard.assessmentStatus === 'IN_PROGRESS'
      ? 'In Progress'
      : 'Completed'

  const assessmentCaption = !dashboard?.hasAssessment
    ? 'Take your baseline assessment'
    : dashboard.assessmentStatus === 'IN_PROGRESS'
      ? 'Resume your baseline assessment'
      : dashboard.codingScore != null && Number(dashboard.codingScore) > 0
        ? `MCQ: ${dashboard.mcqScore}% · Coding: ${dashboard.codingScore}%`
        : `MCQ Score: ${dashboard.mcqScore ?? 0}%`

  const readinessPct = Math.round(Number(dashboard?.readinessScore ?? 0))
  const skillsToImproveCount = dashboard?.skillsToImproveCount ?? 0
  const topGaps = dashboard?.topGaps || []

  const roadmapDone = Boolean(eligibility?.roadmapCompleted)
  const roadmapInProgress = Boolean(eligibility?.hasRoadmap) && !roadmapDone
  const reassessmentDone = (eligibility?.reassessmentAttempts ?? 0) > 0
  const reassessmentActive =
    Boolean(eligibility?.hasInProgressReassessment) ||
    (Boolean(eligibility?.eligible) && !reassessmentDone)

  const stages = [
    {
      id: 1,
      title: 'Skill Assessment',
      status: hasCompletedAssessment
        ? 'Completed'
        : dashboard?.hasAssessment
          ? 'In progress'
          : 'Pending',
      state: hasCompletedAssessment
        ? 'done'
        : dashboard?.hasAssessment
          ? 'active'
          : 'pending',
    },
    {
      id: 2,
      title: 'Skill Gap Analysis',
      status: hasCompletedAssessment ? 'Completed' : 'Pending',
      state: hasCompletedAssessment ? 'done' : 'pending',
    },
    {
      id: 3,
      title: 'Personalized Roadmap',
      status: roadmapDone
        ? 'Completed'
        : roadmapInProgress
          ? `In progress (${eligibility?.completionPercentage ?? 0}%)`
          : hasCompletedAssessment
            ? 'Ready to start'
            : 'Pending',
      state: roadmapDone
        ? 'done'
        : roadmapInProgress || hasCompletedAssessment
          ? 'active'
          : 'pending',
    },
    {
      id: 4,
      title: 'Reassessment',
      status: reassessmentDone
        ? 'Completed'
        : eligibility?.hasInProgressReassessment
          ? 'In progress'
          : eligibility?.eligible
            ? 'Unlocked'
            : 'Pending',
      state: reassessmentDone
        ? 'done'
        : reassessmentActive
          ? 'active'
          : 'pending',
    },
  ]

  const completedStages = stages.filter((s) => s.state === 'done').length

  return (
    <PortalLayout portal="student" variant="compact">
      <PortalHeader
        barTitle="Dashboard"
        title={`Welcome back, ${studentName}!`}
        subtitle="Continue working towards your career goals."
        rightType="avatar"
        profile={{
          name: studentName,
          email: dashboard?.email || storedUser?.email || '',
          career: careerName,
        }}
        largeSubtitle
      />

      <section className="cc-grid-4">
        <StatCard
          label="Selected Career"
          value={careerName}
          caption={selectedTechsText}
          icon={statCareerIcon}
          isMediumValue
          tall
        />
        <StatCard
          label="Assessment Status"
          value={assessmentValue}
          caption={assessmentCaption}
          icon={statAssessmentIcon}
          tall
        />
        <StatCard
          label="Skills to Improve"
          value={
            hasCompletedAssessment ? `${skillsToImproveCount} topics` : '—'
          }
          caption={
            hasCompletedAssessment
              ? topGaps.map((g) => g.topicName).join(', ') ||
                'All topics strong'
              : 'Complete assessment to detect gaps'
          }
          icon={statSkillsIcon}
          tall
        />
        <StatCard
          label="Readiness Score"
          value={`${readinessPct}%`}
          caption={`Status: ${dashboard?.readinessStatus || 'NOT_READY'}`}
          icon={statRoadmapIcon}
          progress={readinessPct}
          tall
        />
      </section>

      <section className="journey-card">
        <div className="journey-header">
          <div>
            <h2 className="cc-section-title">My Learning Journey</h2>
            <p className="portal-subtitle">
              {hasCompletedAssessment
                ? 'Your next step: review your skill gaps and start your personalized roadmap.'
                : 'Your next step: complete your baseline MCQ and Coding assessments.'}
            </p>
          </div>
          <span className="journey-count">
            {completedStages} of {stages.length} stages complete
          </span>
        </div>

        <div className="journey-steps">
          {stages.map((stage) => {
            const stepClass =
              stage.state === 'done'
                ? 'journey-step journey-step--done'
                : stage.state === 'active'
                  ? 'journey-step journey-step--active'
                  : 'journey-step'

            const circleClass =
              stage.state === 'done'
                ? 'journey-circle journey-circle--done'
                : stage.state === 'active'
                  ? 'journey-circle journey-circle--active'
                  : 'journey-circle'

            return (
              <div key={stage.id} className={stepClass}>
                <div className={circleClass}>
                  {stage.state === 'done' ? (
                    <img src={checkWhiteIcon} alt="Completed" />
                  ) : (
                    <span>{stage.id}</span>
                  )}
                </div>
                <p className="journey-step-title">{stage.title}</p>
                <span
                  className={`journey-step-status${
                    stage.state === 'active'
                      ? ' journey-step-status--active'
                      : ''
                  }`}
                >
                  {stage.status}
                </span>
              </div>
            )
          })}
        </div>
      </section>

      <section style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
        <div>
          <h2 className="cc-section-title">Focus Topics</h2>
          <p className="portal-subtitle" style={{ marginTop: 6 }}>
            {hasCompletedAssessment
              ? `Topics prioritized from your ${careerName} skill gap analysis.`
              : 'Complete your baseline assessment to unlock personalized focus topics.'}
          </p>
        </div>

        {topGaps.length === 0 ? (
          <div className="cc-card" style={{ padding: 24 }}>
            <p className="portal-subtitle">
              {hasCompletedAssessment
                ? 'Great job! All evaluated topics scored 75% or above.'
                : 'No focus topics detected yet.'}
            </p>
            <Link
              to={hasCompletedAssessment ? '/skill-gap' : '/assessment/mcq'}
              className="cc-btn cc-btn--navy"
              style={{ marginTop: 14, display: 'inline-flex' }}
            >
              {hasCompletedAssessment
                ? 'View Skill Gap Analysis'
                : 'Start Baseline Assessment'}
            </Link>
          </div>
        ) : (
          <div className="cc-grid-4">
            {topGaps.map((topic) => (
              <article key={topic.gapId} className="topic-card">
                <div>
                  <div className="topic-icon-box">
                    <img src={topicJsIcon} alt="" />
                  </div>
                  <h3 className="topic-card-title">{topic.topicName}</h3>
                  <p className="topic-card-desc">
                    {topic.technologyName} · Current:{' '}
                    {Math.round(Number(topic.performancePercentage))}% (
                    {topic.performanceLevel})
                  </p>
                </div>
                <Link
                  to="/skill-gap"
                  className="cc-btn cc-btn--navy cc-btn--full"
                >
                  View Skill Gap
                </Link>
              </article>
            ))}
          </div>
        )}
      </section>
    </PortalLayout>
  )
}
