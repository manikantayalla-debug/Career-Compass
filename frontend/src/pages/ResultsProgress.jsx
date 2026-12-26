import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function ResultsProgress() {
  const navigate = useNavigate()
  const [progress, setProgress] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }
    let cancelled = false
    fetch('/api/progress/results', {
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
        if (!res.ok) throw new Error('Failed to load results & progress')
        return res.json()
      })
      .then((data) => {
        if (!cancelled && data) setProgress(data)
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || 'Unable to load results')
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

  const studentName = progress?.studentName || storedUser?.fullName || 'Student'
  const careerName = progress?.careerName || 'Not selected'
  const latestScore = Math.round(Number(progress?.latestScore ?? 0))
  const scoreDelta = Math.round(Number(progress?.scoreDelta ?? 0))
  const readiness = Math.round(Number(progress?.overallReadiness ?? 0))
  const topicProgress = progress?.topicProgress || []
  const attempts = progress?.attempts || []

  return (
    <PortalLayout portal="student" variant="compact">
      <PortalHeader
        barTitle="Results & Progress"
        title="Results & Progress"
        subtitle="Track your assessment scores, topic mastery, and overall career readiness."
        rightType="avatar"
        profile={{
          name: studentName,
          email: progress?.email || storedUser?.email || '',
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
          label="Latest Score"
          value={progress?.hasCompletedAssessment ? `${latestScore}%` : '—'}
          caption={
            scoreDelta > 0
              ? `+${scoreDelta}% vs baseline`
              : scoreDelta < 0
                ? `${scoreDelta}% vs baseline`
                : 'Latest assessment total'
          }
          accent
          tall
        />
        <StatCard
          label="Overall Readiness"
          value={`${readiness}%`}
          caption={`Status: ${progress?.readinessStatus || 'NOT_READY'}`}
          progress={readiness}
          tall
        />
        <StatCard
          label="Roadmap Tasks"
          value={`${progress?.roadmapCompletedTasks ?? 0} / ${progress?.roadmapTotalTasks ?? 0}`}
          caption={`${progress?.roadmapCompletionPercentage ?? 0}% practice complete`}
          tall
        />
        <StatCard
          label="Assessments Taken"
          value={String(attempts.length)}
          caption={
            progress?.readinessStatus === 'READY'
              ? 'Career-ready benchmark met!'
              : 'Complete practice & reassess'
          }
          tall
        />
      </section>

      <section className="cc-card" style={{ padding: 24, marginTop: 20 }}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: 12,
            marginBottom: 18,
          }}
        >
          <h2 style={{ fontSize: 18, fontWeight: 600 }}>Topic-Wise Progress</h2>
          <Link to="/reassessment" className="cc-btn cc-btn--outline">
            Take Reassessment
          </Link>
        </div>

        {loading ? (
          <p className="portal-subtitle">Loading your progress...</p>
        ) : topicProgress.length === 0 ? (
          <p style={{ fontSize: 14, color: '#64748b' }}>
            Complete a baseline assessment to view topic-wise progress.
          </p>
        ) : (
          <div style={{ display: 'grid', gap: 16 }}>
            {topicProgress.map((topic) => {
              const basePct = Math.round(Number(topic.baselinePercentage ?? 0))
              const latestPct = Math.round(Number(topic.latestPercentage ?? 0))
              const delta = Math.round(Number(topic.deltaPercentage ?? 0))
              return (
                <div key={topic.topicId} style={{ display: 'grid', gap: 6 }}>
                  <div
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      flexWrap: 'wrap',
                      gap: 8,
                      fontSize: 14,
                      fontWeight: 500,
                    }}
                  >
                    <span>
                      {topic.topicName}{' '}
                      <span style={{ fontSize: 12, color: '#64748b' }}>
                        ({topic.technologyName})
                      </span>
                    </span>
                    <span style={{ color: 'var(--cc-muted)', fontSize: 13 }}>
                      Baseline: {basePct}% · Latest: {latestPct}%{' '}
                      {delta !== 0 && (
                        <strong
                          style={{
                            color: delta > 0 ? '#15803d' : '#b91c1c',
                            marginLeft: 6,
                          }}
                        >
                          ({delta > 0 ? `+${delta}%` : `${delta}%`})
                        </strong>
                      )}
                    </span>
                  </div>
                  <ProgressBar value={latestPct} size="md" tone="navy" />
                </div>
              )
            })}
          </div>
        )}
      </section>

      {attempts.length > 0 && (
        <section className="cc-card" style={{ padding: 24, marginTop: 20 }}>
          <h2 style={{ fontSize: 18, fontWeight: 600, marginBottom: 14 }}>
            Assessment History
          </h2>
          <div style={{ display: 'grid', gap: 10 }}>
            {attempts.map((att, idx) => (
              <div
                key={att.assessmentId}
                style={{
                  padding: 14,
                  borderRadius: 8,
                  border: '1px solid var(--cc-border)',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                  gap: 10,
                  fontSize: 13,
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <StatusBadge
                    tone={
                      att.assessmentType === 'REASSESSMENT' ? 'green' : 'blue'
                    }
                  >
                    #{idx + 1} · {att.assessmentType}
                  </StatusBadge>
                  <span>
                    MCQ: {Math.round(Number(att.mcqScore ?? 0))}% · Coding:{' '}
                    {Math.round(Number(att.codingScore ?? 0))}%
                  </span>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <strong>
                    Total: {Math.round(Number(att.totalScore ?? 0))}%
                  </strong>
                  <span style={{ color: '#64748b' }}>
                    Readiness: {Math.round(Number(att.readinessScore ?? 0))}%
                  </span>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}
    </PortalLayout>
  )
}
