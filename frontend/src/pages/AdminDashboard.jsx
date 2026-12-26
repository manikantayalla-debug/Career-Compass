import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function AdminDashboard() {
  const navigate = useNavigate()
  const [summary, setSummary] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    let cancelled = false
    async function loadDashboard() {
      try {
        const res = await fetch('/api/admin/dashboard', {
          headers: { Authorization: `Bearer ${token}` },
        })
        if (res.status === 401) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          localStorage.removeItem('cc_onboarding_complete')
          navigate('/login', { replace: true })
          return
        }
        if (res.status === 403) {
          navigate('/', { replace: true })
          return
        }
        const payload = await res.json().catch(() => ({}))
        if (!res.ok) {
          if (!cancelled) {
            setError(payload.message || 'Unable to load admin dashboard.')
          }
          return
        }
        if (!cancelled) {
          setSummary(payload)
        }
      } catch {
        if (!cancelled) {
          setError('Unable to reach server. Please try again.')
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    loadDashboard()
    return () => {
      cancelled = true
    }
  }, [navigate])

  const activeStudents = summary ? String(summary.activeStudents) : '—'
  const careerTracks = summary ? String(summary.careerTracks) : '—'
  const avgReadiness = summary ? summary.avgReadiness : 0
  const assessmentsTaken = summary ? String(summary.assessmentsTaken) : '—'
  const recentActivity = summary?.recentActivity || []

  return (
    <PortalLayout portal="admin" variant="compact">
      <PortalHeader
        barTitle="Admin Dashboard"
        title="Admin Dashboard"
        subtitle="Monitor student readiness, career tracks, and assessment content."
        rightType="avatar"
      />

      {error && (
        <div
          className="cc-card"
          role="alert"
          style={{
            padding: '12px 16px',
            marginBottom: 16,
            borderColor: '#ef4444',
            background: 'var(--cc-red-bg)',
            color: 'var(--cc-red-text)',
            fontSize: 14,
          }}
        >
          {error}
        </div>
      )}

      <section className="cc-grid-4">
        <StatCard
          label="Active Students"
          value={activeStudents}
          caption="Registered student accounts"
          tall
        />
        <StatCard
          label="Career Tracks"
          value={careerTracks}
          caption="Seeded in database"
          tall
        />
        <StatCard
          label="Avg. Readiness"
          value={summary ? `${avgReadiness}%` : '—'}
          caption="Across all evaluated tracks"
          progress={avgReadiness}
          accent
          tall
        />
        <StatCard
          label="Assessments Taken"
          value={assessmentsTaken}
          caption="Completed assessments"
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
            marginBottom: 16,
          }}
        >
          <h2 style={{ fontSize: 18, fontWeight: 600 }}>
            Recent Student Activity
          </h2>
          <div style={{ display: 'flex', gap: 10 }}>
            <Link to="/admin/content" className="cc-btn cc-btn--outline">
              Manage Content
            </Link>
            <Link to="/admin/reports" className="cc-btn cc-btn--navy">
              View All Reports
            </Link>
          </div>
        </div>

        {loading ? (
          <p className="portal-subtitle">Loading recent activity...</p>
        ) : recentActivity.length === 0 ? (
          <p className="portal-subtitle">
            No completed student assessments yet.
          </p>
        ) : (
          <div style={{ display: 'grid', gap: 12 }}>
            {recentActivity.map((row) => (
              <div
                key={row.assessmentId}
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  padding: '12px 16px',
                  borderRadius: 8,
                  border: '1px solid var(--cc-border)',
                  flexWrap: 'wrap',
                  gap: 8,
                }}
              >
                <div>
                  <div style={{ fontWeight: 600, fontSize: 14 }}>
                    {row.studentName}
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                    {row.careerName}
                  </div>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <span style={{ fontWeight: 600, fontSize: 14 }}>
                    {row.score}%
                  </span>
                  <StatusBadge
                    tone={
                      row.readinessStatus === 'Needs Practice' ? 'grey' : 'blue'
                    }
                  >
                    {row.readinessStatus}
                  </StatusBadge>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </PortalLayout>
  )
}
