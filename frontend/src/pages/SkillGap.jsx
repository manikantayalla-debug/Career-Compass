import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'
import { studentDashboardData } from '../data/mockData.js'

const DEFAULT_SKILL_GAPS = [
  {
    id: 'js-async',
    skill: 'Asynchronous JavaScript & Promises',
    current: 45,
    target: 80,
    priority: 'High Priority',
    tone: 'blue',
  },
  {
    id: 'sql-joins',
    skill: 'SQL Joins & Query Optimization',
    current: 52,
    target: 80,
    priority: 'High Priority',
    tone: 'blue',
  },
  {
    id: 'react-state',
    skill: 'React Hooks & State Management',
    current: 64,
    target: 85,
    priority: 'Medium',
    tone: 'grey',
  },
  {
    id: 'git-workflow',
    skill: 'Git Branching & Pull Requests',
    current: 78,
    target: 85,
    priority: 'On Track',
    tone: 'grey',
  },
]

export default function SkillGap() {
  const navigate = useNavigate()
  const [selection, setSelection] = useState(null)

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }
    let cancelled = false
    fetch('/api/careers/selection', {
      headers: { Authorization: `Bearer ${token}` },
    })
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (!cancelled && data) setSelection(data)
      })
      .catch(() => {})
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
  const studentName = storedUser?.fullName || studentDashboardData.studentName
  const careerName =
    selection?.careerName || studentDashboardData.stats[0].value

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
          career: selection?.careerName || 'Not selected',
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
          value="70%"
          caption="Target benchmark: 85%"
          progress={70}
          accent
          tall
        />
        <StatCard
          label="Priority Gaps"
          value="2"
          caption="Topics below 60% mastery"
          tall
        />
        <StatCard
          label="Recommended Action"
          value="Practice"
          caption="Focus on JS Async & SQL Joins"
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
            <p style={{ fontSize: 13, color: 'var(--cc-muted)' }}>
              Focus on high-priority gaps first to raise your readiness score.
            </p>
          </div>
          <Link to="/learning" className="cc-btn cc-btn--navy">
            Go to Learning &amp; Practice
          </Link>
        </div>

        <div style={{ display: 'grid', gap: 16 }}>
          {DEFAULT_SKILL_GAPS.map((item) => (
            <div
              key={item.id}
              style={{
                padding: 16,
                borderRadius: 8,
                border: '1px solid var(--cc-border)',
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
                <span style={{ fontWeight: 600, fontSize: 14 }}>
                  {item.skill}
                </span>
                <StatusBadge tone={item.tone}>{item.priority}</StatusBadge>
              </div>
              <ProgressBar value={item.current} size="md" tone="blue" />
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  fontSize: 12,
                  color: 'var(--cc-muted)',
                }}
              >
                <span>Current: {item.current}%</span>
                <span>Target: {item.target}%</span>
              </div>
            </div>
          ))}
        </div>
      </section>
    </PortalLayout>
  )
}
