import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function SkillGap() {
  const navigate = useNavigate()
  const [summary, setSummary] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }
    let cancelled = false
    fetch('/api/skill-gaps', {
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
        return res.ok ? res.json() : null
      })
      .then((data) => {
        if (!cancelled && data) setSummary(data)
      })
      .catch(() => {})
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
  const careerName = summary?.careerName || 'Not selected'
  const readinessScore = Math.round(Number(summary?.readinessScore ?? 0))
  const priorityGaps = (summary?.weakCount ?? 0) + (summary?.averageCount ?? 0)
  const gaps = summary?.gaps || []
  const topFocus =
    gaps
      .filter((g) => g.performanceLevel !== 'STRONG')
      .slice(0, 2)
      .map((g) => g.topicName)
      .join(' & ') || 'All topics on track'

  return (
    <PortalLayout portal="student" variant="compact">
      <PortalHeader
        barTitle="Skill Gap Analysis"
        title="Skill Gap Analysis"
        subtitle={`Comparing your current proficiency against ${careerName} expectations.`}
        rightType="avatar"
        profile={{
          name: studentName,
          email: storedUser?.email || 'student@careercompass.edu',
          career: careerName,
        }}
        largeSubtitle
      />

      <section className="cc-grid-4">
        <StatCard
          label="Target Track"
          value={careerName}
          caption="Selected career goal"
          isMediumValue
          tall
        />
        <StatCard
          label="Current Readiness"
          value={`${readinessScore}%`}
          caption={`Status: ${summary?.readinessStatus || 'NOT_READY'}`}
          progress={readinessScore}
          accent
          tall
        />
        <StatCard
          label="Priority Gaps"
          value={String(priorityGaps)}
          caption="Topics below 75% mastery"
          tall
        />
        <StatCard
          label="Recommended Action"
          value={summary?.hasResults ? 'Practice' : 'Assess'}
          caption={
            summary?.hasResults
              ? `Focus on ${topFocus}`
              : 'Complete Baseline Assessment first'
          }
          isMediumValue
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
          <div>
            <h2 style={{ fontSize: 18, fontWeight: 600, marginBottom: 4 }}>
              Skill Breakdown
            </h2>
            <p style={{ fontSize: 13, color: '#64748b' }}>
              Topics scored from your MCQ and Coding assessments (WEAK &lt; 50%,
              AVERAGE 50–74%, STRONG ≥ 75%).
            </p>
          </div>
          <Link
            to={summary?.hasResults ? '/learning' : '/assessment/mcq'}
            className="cc-btn cc-btn--navy"
          >
            {summary?.hasResults
              ? 'Go to Learning & Practice'
              : 'Take Baseline Assessment'}
          </Link>
        </div>

        {loading ? (
          <p className="portal-subtitle">Analyzing your skill gaps...</p>
        ) : !summary?.hasResults || gaps.length === 0 ? (
          <div className="cc-card--soft" style={{ padding: 20 }}>
            <p style={{ fontSize: 14, color: '#475569' }}>
              No skill gap data yet. Complete your Baseline MCQ and Coding
              assessments to see your topic-by-topic breakdown.
            </p>
          </div>
        ) : (
          <div style={{ display: 'grid', gap: 16 }}>
            {gaps.map((item) => {
              const pct = Math.round(Number(item.performancePercentage ?? 0))
              const tone =
                item.performanceLevel === 'WEAK'
                  ? 'red'
                  : item.performanceLevel === 'AVERAGE'
                    ? 'blue'
                    : 'green'
              return (
                <div
                  key={item.gapId}
                  style={{
                    padding: 16,
                    borderRadius: 8,
                    border: '1px solid #e2e8f0',
                    display: 'grid',
                    gap: 8,
                  }}
                >
                  <div
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      gap: 12,
                    }}
                  >
                    <div>
                      <span style={{ fontWeight: 600, fontSize: 14 }}>
                        {item.topicName}
                      </span>
                      <span
                        style={{
                          marginLeft: 8,
                          fontSize: 12,
                          color: '#64748b',
                        }}
                      >
                        ({item.technologyName} · {item.skillName})
                      </span>
                    </div>
                    <StatusBadge tone={tone}>
                      {item.performanceLevel} · {item.priorityLabel}
                    </StatusBadge>
                  </div>
                  <ProgressBar value={pct} size="md" tone="blue" />
                  <div
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      fontSize: 12,
                      color: '#64748b',
                    }}
                  >
                    <span>Current: {pct}%</span>
                    <span>Target: {item.targetPercentage}%</span>
                  </div>
                </div>
              )
            })}
          </div>
        )}
      </section>
    </PortalLayout>
  )
}
