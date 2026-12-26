import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function AdminReports() {
  const navigate = useNavigate()
  const [reports, setReports] = useState([])
  const [violations, setViolations] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [query, setQuery] = useState('')
  const [activeTab, setActiveTab] = useState('reports')
  const [selectedSnapshot, setSelectedSnapshot] = useState(null)

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    let cancelled = false
    async function loadReports() {
      try {
        const res = await fetch('/api/admin/reports', {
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
            setError(payload.message || 'Unable to load reports.')
          }
          return
        }
        if (!cancelled) {
          setReports(
            Array.isArray(payload.studentReports) ? payload.studentReports : []
          )
          setViolations(
            Array.isArray(payload.violations) ? payload.violations : []
          )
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

    loadReports()
    return () => {
      cancelled = true
    }
  }, [navigate])

  const q = query.trim().toLowerCase()
  const filteredReports = reports.filter(
    (r) =>
      !q ||
      r.studentName.toLowerCase().includes(q) ||
      r.email.toLowerCase().includes(q) ||
      r.careerName.toLowerCase().includes(q)
  )
  const filteredViolations = violations.filter(
    (v) =>
      !q ||
      v.studentName.toLowerCase().includes(q) ||
      v.email.toLowerCase().includes(q) ||
      v.violationType.toLowerCase().includes(q)
  )

  return (
    <PortalLayout portal="admin" variant="compact">
      <PortalHeader
        barTitle="Student Reports"
        title="Student Reports"
        subtitle="Review student assessment performance, readiness, and proctoring logs."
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

      {selectedSnapshot && (
        <div
          role="dialog"
          aria-modal="true"
          onClick={() => setSelectedSnapshot(null)}
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 1000,
            background: 'rgba(0, 0, 0, 0.72)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 24,
          }}
        >
          <div
            className="cc-card"
            onClick={(e) => e.stopPropagation()}
            style={{ padding: 20, maxWidth: 820, width: '100%' }}
          >
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                marginBottom: 12,
              }}
            >
              <div>
                <h3 style={{ fontSize: 16, fontWeight: 600 }}>
                  {selectedSnapshot.studentName} —{' '}
                  {selectedSnapshot.violationType}
                </h3>
                <p style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                  Strike {selectedSnapshot.strikeNumber}
                </p>
              </div>
              <button
                type="button"
                className="cc-btn cc-btn--outline"
                onClick={() => setSelectedSnapshot(null)}
              >
                Close
              </button>
            </div>
            <img
              src={selectedSnapshot.snapshotData}
              alt="Proctoring violation snapshot"
              style={{
                width: '100%',
                borderRadius: 8,
                border: '1px solid var(--cc-border)',
              }}
            />
          </div>
        </div>
      )}

      <section className="cc-card" style={{ padding: 24 }}>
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
          <h2 style={{ fontSize: 18, fontWeight: 600 }}>
            {activeTab === 'reports'
              ? 'Readiness Summary'
              : 'Proctoring Violations'}
          </h2>
          <div
            style={{
              display: 'flex',
              gap: 8,
              alignItems: 'center',
              flexWrap: 'wrap',
            }}
          >
            <input
              type="search"
              className="cc-search-input"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search by student, track, or type..."
            />
            <button
              type="button"
              className={`cc-btn ${activeTab === 'reports' ? 'cc-btn--navy' : 'cc-btn--outline'}`}
              onClick={() => setActiveTab('reports')}
            >
              Reports ({filteredReports.length})
            </button>
            <button
              type="button"
              className={`cc-btn ${activeTab === 'violations' ? 'cc-btn--navy' : 'cc-btn--outline'}`}
              onClick={() => setActiveTab('violations')}
            >
              Violations ({filteredViolations.length})
            </button>
          </div>
        </div>

        {loading ? (
          <p className="portal-subtitle">Loading reports...</p>
        ) : activeTab === 'reports' ? (
          filteredReports.length === 0 ? (
            <p className="portal-subtitle">
              No matching student reports found.
            </p>
          ) : (
            <div style={{ display: 'grid', gap: 12 }}>
              {filteredReports.map((student) => (
                <div
                  key={student.assessmentId}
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
                      flexWrap: 'wrap',
                      gap: 8,
                    }}
                  >
                    <div>
                      <span style={{ fontWeight: 600, fontSize: 14 }}>
                        {student.studentName}
                      </span>{' '}
                      <span style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                        ({student.email})
                      </span>
                    </div>
                    <StatusBadge
                      tone={
                        student.status === 'Needs Practice' ? 'grey' : 'blue'
                      }
                    >
                      {student.status}
                    </StatusBadge>
                  </div>
                  <div
                    style={{
                      display: 'flex',
                      flexWrap: 'wrap',
                      gap: 8,
                    }}
                  >
                    <span
                      style={{
                        padding: '4px 10px',
                        borderRadius: 6,
                        background: 'var(--cc-pill-grey-bg)',
                        fontSize: 12,
                        color: 'var(--cc-muted)',
                      }}
                    >
                      Track:{' '}
                      <strong style={{ color: 'var(--cc-text)' }}>
                        {student.careerName}
                      </strong>
                    </span>
                    <span
                      style={{
                        padding: '4px 10px',
                        borderRadius: 6,
                        background: 'var(--cc-pill-grey-bg)',
                        fontSize: 12,
                        color: 'var(--cc-muted)',
                      }}
                    >
                      MCQ:{' '}
                      <strong style={{ color: 'var(--cc-text)' }}>
                        {student.mcqScore}%
                      </strong>
                    </span>
                    <span
                      style={{
                        padding: '4px 10px',
                        borderRadius: 6,
                        background: 'var(--cc-pill-grey-bg)',
                        fontSize: 12,
                        color: 'var(--cc-muted)',
                      }}
                    >
                      Coding:{' '}
                      <strong style={{ color: 'var(--cc-text)' }}>
                        {student.codingScore}%
                      </strong>
                    </span>
                    <span
                      style={{
                        padding: '4px 10px',
                        borderRadius: 6,
                        background: 'var(--cc-soft-blue)',
                        fontSize: 12,
                        color: 'var(--cc-muted)',
                      }}
                    >
                      Readiness:{' '}
                      <strong style={{ color: 'var(--cc-text)' }}>
                        {student.readiness}%
                      </strong>
                    </span>
                    <span
                      style={{
                        padding: '4px 10px',
                        borderRadius: 6,
                        background:
                          student.strikeCount > 0
                            ? 'var(--cc-red-bg)'
                            : 'var(--cc-pill-grey-bg)',
                        fontSize: 12,
                        color:
                          student.strikeCount > 0
                            ? 'var(--cc-red-text)'
                            : 'var(--cc-muted)',
                      }}
                    >
                      Strikes:{' '}
                      <strong
                        style={{
                          color:
                            student.strikeCount > 0
                              ? 'var(--cc-red-text)'
                              : 'var(--cc-text)',
                        }}
                      >
                        {student.strikeCount}
                      </strong>
                    </span>
                  </div>
                  <ProgressBar
                    value={student.readiness}
                    size="sm"
                    tone="navy"
                  />
                </div>
              ))}
            </div>
          )
        ) : filteredViolations.length === 0 ? (
          <p className="portal-subtitle">No proctoring violations logged.</p>
        ) : (
          <div style={{ display: 'grid', gap: 12 }}>
            {filteredViolations.map((v) => (
              <div
                key={v.violationId}
                style={{
                  padding: 16,
                  borderRadius: 8,
                  border: '1px solid var(--cc-border)',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                  gap: 12,
                }}
              >
                <div>
                  <div style={{ fontWeight: 600, fontSize: 14 }}>
                    {v.studentName}{' '}
                    <span style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                      ({v.email})
                    </span>
                  </div>
                  <div
                    style={{
                      display: 'flex',
                      flexWrap: 'wrap',
                      alignItems: 'center',
                      gap: 8,
                      marginTop: 6,
                    }}
                  >
                    <span
                      style={{
                        padding: '3px 10px',
                        borderRadius: 6,
                        background: 'var(--cc-amber-bg)',
                        color: 'var(--cc-amber-text)',
                        fontSize: 12,
                        fontWeight: 600,
                      }}
                    >
                      {v.violationType}
                    </span>
                    <span style={{ fontSize: 12, color: 'var(--cc-text)' }}>
                      Strike {v.strikeNumber}
                    </span>
                    {v.loggedAt && (
                      <span style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                        · {new Date(v.loggedAt).toLocaleString()}
                      </span>
                    )}
                  </div>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <StatusBadge tone="red">Strike {v.strikeNumber}</StatusBadge>
                  {v.snapshotData && (
                    <button
                      type="button"
                      className="cc-btn cc-btn--outline"
                      style={{ padding: '6px 12px', fontSize: 12 }}
                      onClick={() => setSelectedSnapshot(v)}
                    >
                      View Snapshot
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </PortalLayout>
  )
}
