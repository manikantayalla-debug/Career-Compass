import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function Reassessment() {
  const navigate = useNavigate()
  const [eligibility, setEligibility] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }
    let cancelled = false
    fetch('/api/progress/reassessment-eligibility', {
      headers: { Authorization: `Bearer ${token}` },
    })
      .then(async (res) => {
        if (res.status === 401) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          localStorage.removeItem('cc_onboarding_complete')
          navigate('/login', { replace: true })
          return null
        }
        if (!res.ok) throw new Error('Unable to check reassessment eligibility')
        return res.json()
      })
      .then((data) => {
        if (!cancelled && data) setEligibility(data)
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || 'Unable to load status')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [navigate])

  const storedUser = (() => {
    try {
      return JSON.parse(localStorage.getItem('cc_user') || 'null')
    } catch {
      return null
    }
  })()
  const studentName = storedUser?.fullName || 'Student'
  const careerName = eligibility?.careerName || 'Not selected'
  const baselinePct = Math.round(Number(eligibility?.baselineScore ?? 0))
  const targetPct = Math.round(Number(eligibility?.targetScore ?? 85))

  return (
    <PortalLayout portal="student" variant="compact">
      <PortalHeader
        barTitle="Reassessment"
        title="Reassessment"
        subtitle="Retake the skill assessment after completing your practice roadmap to measure improvement."
        rightType="avatar"
        profile={{
          name: studentName,
          email: storedUser?.email || 'student@careercompass.edu',
          career: careerName,
        }}
        largeSubtitle
      />

      {error && (
        <div
          className="cc-card"
          style={{
            padding: 14,
            marginBottom: 16,
            borderColor: '#fecaca',
            background: '#fef2f2',
            color: '#b91c1c',
            fontSize: 13,
          }}
          role="alert"
        >
          {error}
        </div>
      )}

      <section className="cc-grid-4">
        <StatCard
          label="Baseline Score"
          value={eligibility?.hasBaselineCompleted ? `${baselinePct}%` : '—'}
          caption="Initial diagnostic score"
          tall
        />
        <StatCard
          label="Target Score"
          value={`${targetPct}%`}
          caption="Recommended readiness goal"
          accent
          tall
        />
        <StatCard
          label="Attempts Used"
          value={String(eligibility?.reassessmentAttempts ?? 0)}
          caption={
            eligibility?.hasRoadmap
              ? `Roadmap: ${eligibility.completedTasks}/${eligibility.totalTasks} tasks`
              : 'No active roadmap'
          }
          tall
        />
        <StatCard
          label="Status"
          value={
            loading ? '...' : eligibility?.eligible ? 'Eligible' : 'Locked'
          }
          caption={eligibility?.reason || 'Checking eligibility...'}
          isMediumValue
          tall
        />
      </section>

      {!loading && eligibility && !eligibility.eligible && (
        <section
          className="cc-card"
          style={{
            padding: 20,
            marginTop: 20,
            borderColor: '#fde68a',
            background: '#fffbeb',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: 12,
          }}
        >
          <div>
            <h2 style={{ fontSize: 16, fontWeight: 600, color: '#92400e' }}>
              Reassessment Locked
            </h2>
            <p style={{ fontSize: 13, color: '#78350f', marginTop: 4 }}>
              {eligibility.reason}
            </p>
          </div>
          <Link
            to={
              eligibility.hasBaselineCompleted ? '/learning' : '/assessment/mcq'
            }
            className="cc-btn cc-btn--navy"
          >
            {eligibility.hasBaselineCompleted
              ? 'Complete Roadmap Tasks'
              : 'Take Baseline Assessment'}
          </Link>
        </section>
      )}

      <section className="cc-grid-2" style={{ marginTop: 20 }}>
        <article className="cc-card" style={{ padding: 24 }}>
          <div style={{ marginBottom: 10 }}>
            <StatusBadge tone="blue">Part 1 · MCQ</StatusBadge>
          </div>
          <h2 style={{ fontSize: 18, fontWeight: 600, marginBottom: 8 }}>
            Conceptual &amp; Technical MCQ
          </h2>
          <p
            style={{
              fontSize: 13,
              color: 'var(--cc-muted)',
              lineHeight: 1.6,
              marginBottom: 18,
            }}
          >
            Test your updated understanding of core concepts, debugging, and
            best practices in your selected technology stack.
          </p>
          {eligibility?.eligible ? (
            <Link
              to="/assessment/mcq?mode=reassessment"
              className="cc-btn cc-btn--navy"
            >
              {eligibility.hasInProgressReassessment
                ? 'Resume MCQ Reassessment'
                : 'Start MCQ Reassessment'}
            </Link>
          ) : (
            <button
              type="button"
              disabled
              className="cc-btn cc-btn--outline"
              style={{ opacity: 0.6, cursor: 'not-allowed' }}
            >
              Locked Until Roadmap Complete
            </button>
          )}
        </article>

        <article className="cc-card" style={{ padding: 24 }}>
          <div style={{ marginBottom: 10 }}>
            <StatusBadge tone="blue">Part 2 · Coding</StatusBadge>
          </div>
          <h2 style={{ fontSize: 18, fontWeight: 600, marginBottom: 8 }}>
            Hands-On Coding Challenge
          </h2>
          <p
            style={{
              fontSize: 13,
              color: 'var(--cc-muted)',
              lineHeight: 1.6,
              marginBottom: 18,
            }}
          >
            Solve practical coding problems and verify your solutions against
            sample and hidden test cases.
          </p>
          {eligibility?.eligible ? (
            <Link to="/assessment/coding" className="cc-btn cc-btn--navy">
              Start Coding Reassessment
            </Link>
          ) : (
            <button
              type="button"
              disabled
              className="cc-btn cc-btn--outline"
              style={{ opacity: 0.6, cursor: 'not-allowed' }}
            >
              Locked Until Roadmap Complete
            </button>
          )}
        </article>
      </section>
    </PortalLayout>
  )
}
