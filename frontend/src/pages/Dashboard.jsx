import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import { studentDashboardData } from '../data/mockData.js'

import statCareerIcon from '../assets/icons/stat-career.svg'
import statAssessmentIcon from '../assets/icons/stat-assessment.svg'
import statSkillsIcon from '../assets/icons/stat-skills.svg'
import statRoadmapIcon from '../assets/icons/stat-roadmap.svg'
import checkWhiteIcon from '../assets/icons/check-white.svg'
import topicJsIcon from '../assets/icons/topic-js.svg'
import topicReactIcon from '../assets/icons/topic-react.svg'
import topicSqlIcon from '../assets/icons/topic-sql.svg'
import topicGitIcon from '../assets/icons/topic-git.svg'

const STAT_ICONS = {
  'stat-career': statCareerIcon,
  'stat-assessment': statAssessmentIcon,
  'stat-skills': statSkillsIcon,
  'stat-roadmap': statRoadmapIcon,
}

const TOPIC_ICONS = {
  'topic-js': topicJsIcon,
  'topic-react': topicReactIcon,
  'topic-sql': topicSqlIcon,
  'topic-git': topicGitIcon,
}

export default function Dashboard({ data = studentDashboardData }) {
  const navigate = useNavigate()
  const [selection, setSelection] = useState(null)
  const [assessmentSummary, setAssessmentSummary] = useState(null)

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
      fetch('/api/assessments/latest', { headers }).catch(() => null),
    ])
      .then(async ([selectionRes, assessmentRes]) => {
        if (selectionRes.status === 401 || assessmentRes?.status === 401) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          localStorage.removeItem('cc_onboarding_complete')
          navigate('/login', { replace: true })
          return
        }

        if (selectionRes.ok) {
          const payload = await selectionRes.json()
          if (!cancelled) {
            if (!payload.onboardingComplete) {
              localStorage.setItem('cc_onboarding_complete', 'false')
              navigate('/career-selection', { replace: true })
              return
            }
            localStorage.setItem('cc_onboarding_complete', 'true')
            setSelection(payload)
          }
        }

        if (assessmentRes?.ok) {
          const summary = await assessmentRes.json()
          if (!cancelled) {
            setAssessmentSummary(summary)
          }
        }
      })
      .catch(() => {})

    return () => {
      cancelled = true
    }
  }, [navigate])

  const studentName = storedUser?.fullName || data.studentName
  const completedStatuses = new Set([
    'SUBMITTED',
    'AUTO_SUBMITTED_VIOLATION',
    'AUTO_SUBMITTED_TIMEOUT',
  ])
  const hasCompletedAssessment = Boolean(
    assessmentSummary?.hasAssessment &&
    completedStatuses.has(assessmentSummary.status)
  )
  const hasInProgressAssessment = Boolean(
    assessmentSummary?.hasAssessment &&
    assessmentSummary.status === 'IN_PROGRESS'
  )
  const hasCompletedReassessment = Boolean(
    hasCompletedAssessment &&
    assessmentSummary?.assessmentType === 'REASSESSMENT'
  )

  const journeyStages = [
    {
      id: 1,
      title: 'Skill Assessment',
      status: hasCompletedAssessment
        ? 'Completed'
        : hasInProgressAssessment
          ? 'In progress'
          : 'Not started',
      state: hasCompletedAssessment ? 'done' : 'active',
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
      status: hasCompletedReassessment
        ? 'Completed'
        : hasCompletedAssessment
          ? 'In progress'
          : 'Pending',
      state: hasCompletedReassessment
        ? 'done'
        : hasCompletedAssessment
          ? 'active'
          : 'pending',
    },
    {
      id: 4,
      title: 'Reassessment',
      status: hasCompletedReassessment ? 'Completed' : 'Pending',
      state: hasCompletedReassessment ? 'done' : 'pending',
    },
  ]
  const completedJourneyCount = journeyStages.filter(
    (s) => s.state === 'done'
  ).length
  const journeySummary = `${completedJourneyCount} of ${journeyStages.length} stages complete`
  const journeySubtitle = hasCompletedReassessment
    ? 'Great job! All stages of your learning journey are complete.'
    : hasCompletedAssessment
      ? 'Your next step: follow your personalized learning roadmap.'
      : hasInProgressAssessment
        ? 'Your next step: finish your in-progress baseline skill assessment.'
        : 'Your next step: take your baseline skill assessment to unlock your roadmap.'

  const stats = data.stats.map((stat) => {
    if (stat.id === 'selected-career' && selection?.careerName) {
      return { ...stat, value: selection.careerName }
    }
    if (stat.id === 'assessment-status' && assessmentSummary) {
      if (!assessmentSummary.hasAssessment) {
        return {
          ...stat,
          value: 'Not Started',
          caption: 'Take your baseline assessment',
        }
      }
      if (assessmentSummary.status === 'IN_PROGRESS') {
        return {
          ...stat,
          value: 'In Progress',
          caption: 'Resume your baseline assessment',
        }
      }
      const scoreLabel =
        assessmentSummary.codingScore != null &&
        Number(assessmentSummary.codingScore) > 0
          ? `MCQ: ${assessmentSummary.mcqScore}% · Coding: ${assessmentSummary.codingScore}%`
          : assessmentSummary.mcqScore != null
            ? `MCQ Score: ${assessmentSummary.mcqScore}%`
            : 'Skill assessment submitted'
      return {
        ...stat,
        value: 'Completed',
        caption: scoreLabel,
      }
    }
    if (
      stat.id === 'skills-to-improve' &&
      selection?.selectedTechnologies?.length
    ) {
      const names = selection.selectedTechnologies.map((t) => t.name).join(', ')
      return { ...stat, caption: names }
    }
    return stat
  })

  return (
    <PortalLayout portal="student" variant="compact">
      <PortalHeader
        barTitle="Dashboard"
        title={`Welcome back, ${studentName}!`}
        subtitle="Continue working towards your career goals."
        rightType="avatar"
        profile={{
          name: studentName,
          email: storedUser?.email || 'student@careercompass.edu',
          career: selection?.careerName || 'Not selected',
        }}
        largeSubtitle
      />

      <section className="cc-grid-4">
        {stats.map((stat) => (
          <StatCard
            key={stat.id}
            label={stat.label}
            value={stat.value}
            caption={stat.caption}
            icon={STAT_ICONS[stat.icon]}
            isMediumValue={stat.isMediumValue}
            progress={stat.progress}
            tall
          />
        ))}
      </section>

      <section className="journey-card">
        <div className="journey-header">
          <div>
            <h2 className="cc-section-title">My Learning Journey</h2>
            <p className="portal-subtitle">{journeySubtitle}</p>
          </div>
          <span className="journey-count">{journeySummary}</span>
        </div>

        <div className="journey-steps">
          {journeyStages.map((stage) => {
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
          <h2 className="cc-section-title">Recommended Learning</h2>
          <p className="portal-subtitle" style={{ marginTop: 6 }}>
            Focus on these four skills to move closer to your{' '}
            {selection?.careerName || 'target'} career.
          </p>
        </div>

        <div className="cc-grid-4">
          {data.recommendedLearning.map((topic) => (
            <article key={topic.id} className="topic-card">
              <div>
                <div className="topic-icon-box">
                  <img src={TOPIC_ICONS[topic.icon]} alt="" />
                </div>
                <h3 className="topic-card-title">{topic.title}</h3>
                <p className="topic-card-desc">{topic.description}</p>
              </div>
              <Link to="/learning" className="cc-btn cc-btn--navy cc-btn--full">
                Start Learning
              </Link>
            </article>
          ))}
        </div>
      </section>
    </PortalLayout>
  )
}
