import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function AdminReports() {
  const navigate = useNavigate()
  const [reports, setReports] = useState([])
  const [violations, setViolations] = useState([])
  const [students, setStudents] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionMessage, setActionMessage] = useState('')
  const [query, setQuery] = useState('')
  const [activeTab, setActiveTab] = useState('reports')
  const [selectedSnapshot, setSelectedSnapshot] = useState(null)
  const [studentDetail, setStudentDetail] = useState(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [confirmAction, setConfirmAction] = useState(null)
  const [busyUserId, setBusyUserId] = useState(null)

  const loadData = useCallback(async () => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    try {
      const [reportsRes, usersRes] = await Promise.all([
        fetch('/api/admin/reports', {
          headers: { Authorization: `Bearer ${token}` },
        }),
        fetch('/api/admin/users', {
          headers: { Authorization: `Bearer ${token}` },
        }),
      ])

      if (reportsRes.status === 401 || usersRes.status === 401) {
        localStorage.removeItem('cc_token')
        localStorage.removeItem('cc_user')
        localStorage.removeItem('cc_onboarding_complete')
        navigate('/login', { replace: true })
        return
      }
      if (reportsRes.status === 403 || usersRes.status === 403) {
        navigate('/', { replace: true })
        return
      }

      const reportsPayload = await reportsRes.json().catch(() => ({}))
      if (!reportsRes.ok) {
        setError(reportsPayload.message || 'Unable to load reports.')
        return
      }

      const usersPayload = await usersRes.json().catch(() => [])
      setReports(
        Array.isArray(reportsPayload.studentReports)
          ? reportsPayload.studentReports
          : []
      )
      setViolations(
        Array.isArray(reportsPayload.violations)
          ? reportsPayload.violations
          : []
      )
      if (usersRes.ok && Array.isArray(usersPayload)) {
        setStudents(usersPayload)
      }
    } catch {
      setError('Unable to reach server. Please try again.')
    } finally {
      setLoading(false)
    }
  }, [navigate])

  useEffect(() => {
    let cancelled = false
    Promise.resolve().then(() => {
      if (!cancelled) {
        void loadData()
      }
    })
    return () => {
      cancelled = true
    }
  }, [loadData])

  async function handleStudentAction(userId, type, email) {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }
    setError('')
    setActionMessage('')
    setBusyUserId(userId)
    try {
      const url =
        type === 'reset'
          ? `/api/admin/users/${userId}/reset`
          : `/api/admin/users/${userId}`
      const res = await fetch(url, {
        method: type === 'reset' ? 'POST' : 'DELETE',
        headers: { Authorization: `Bearer ${token}` },
      })
      if (!res.ok) {
        const errPayload = await res.json().catch(() => ({}))
        setError(errPayload.message || `Unable to ${type} student.`)
        return
      }
      setConfirmAction(null)
      setActionMessage(
        type === 'reset'
          ? `Reset all progress and onboarding for ${email}.`
          : `Deleted user account ${email}.`
      )
      await loadData()
    } catch {
      setError('Unable to reach server. Please try again.')
    } finally {
      setBusyUserId(null)
    }
  }

  async function openStudentDetail(userId) {
    if (!userId) return
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }
    setError('')
    setDetailLoading(true)
    setStudentDetail({ loading: true })
    try {
      const res = await fetch(`/api/admin/users/${userId}`, {
        headers: { Authorization: `Bearer ${token}` },
      })
      if (res.status === 401) {
        navigate('/login', { replace: true })
        return
      }
      const payload = await res.json().catch(() => ({}))
      if (!res.ok) {
        setStudentDetail(null)
        setError(payload.message || 'Unable to load student details.')
        return
      }
      setStudentDetail(payload)
    } catch {
      setStudentDetail(null)
      setError('Unable to reach server. Please try again.')
    } finally {
      setDetailLoading(false)
    }
  }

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
  const filteredStudents = students.filter(
    (s) =>
      !q ||
      s.fullName.toLowerCase().includes(q) ||
      s.email.toLowerCase().includes(q) ||
      (s.prnRollNo && s.prnRollNo.toLowerCase().includes(q)) ||
      s.careerName.toLowerCase().includes(q)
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

      {studentDetail && (
        <div
          role="dialog"
          aria-modal="true"
          onClick={() => setStudentDetail(null)}
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 900,
            background: 'rgba(0, 0, 0, 0.65)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 24,
          }}
        >
          <div
            className="cc-card"
            onClick={(e) => e.stopPropagation()}
            style={{
              padding: 24,
              maxWidth: 900,
              width: '100%',
              maxHeight: '88vh',
              overflowY: 'auto',
              display: 'grid',
              gap: 18,
            }}
          >
            {detailLoading || studentDetail.loading ? (
              <p className="portal-subtitle">Loading student details...</p>
            ) : (
              <>
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'flex-start',
                    gap: 12,
                    flexWrap: 'wrap',
                  }}
                >
                  <div>
                    <h3 style={{ fontSize: 18, fontWeight: 700 }}>
                      {studentDetail.fullName}
                    </h3>
                    <p
                      style={{
                        fontSize: 13,
                        color: 'var(--cc-muted)',
                        marginTop: 2,
                      }}
                    >
                      {studentDetail.email}
                      {studentDetail.prnRollNo
                        ? ` · PRN: ${studentDetail.prnRollNo}`
                        : ''}
                      {` · Track: ${studentDetail.careerName}`}
                    </p>
                  </div>
                  <button
                    type="button"
                    className="cc-btn cc-btn--sm cc-btn--outline"
                    onClick={() => setStudentDetail(null)}
                  >
                    Close
                  </button>
                </div>

                <div
                  style={{
                    display: 'grid',
                    gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))',
                    gap: 12,
                  }}
                >
                  <div
                    style={{
                      padding: 12,
                      borderRadius: 8,
                      border: '1px solid var(--cc-border)',
                    }}
                  >
                    <div style={{ fontSize: 11, color: 'var(--cc-muted)' }}>
                      Baseline Score
                    </div>
                    <div
                      style={{ fontSize: 20, fontWeight: 700, marginTop: 2 }}
                    >
                      {Math.round(Number(studentDetail.baselineScore ?? 0))}%
                    </div>
                  </div>
                  <div
                    style={{
                      padding: 12,
                      borderRadius: 8,
                      border: '1px solid var(--cc-border)',
                    }}
                  >
                    <div style={{ fontSize: 11, color: 'var(--cc-muted)' }}>
                      Latest Score
                    </div>
                    <div
                      style={{ fontSize: 20, fontWeight: 700, marginTop: 2 }}
                    >
                      {Math.round(Number(studentDetail.latestScore ?? 0))}%
                      {Number(studentDetail.scoreDelta ?? 0) !== 0 && (
                        <span
                          style={{
                            fontSize: 12,
                            marginLeft: 6,
                            color:
                              Number(studentDetail.scoreDelta) > 0
                                ? 'var(--cc-green-text)'
                                : 'var(--cc-red-text)',
                          }}
                        >
                          ({Number(studentDetail.scoreDelta) > 0 ? '+' : ''}
                          {Math.round(Number(studentDetail.scoreDelta))}%)
                        </span>
                      )}
                    </div>
                  </div>
                  <div
                    style={{
                      padding: 12,
                      borderRadius: 8,
                      border: '1px solid var(--cc-border)',
                    }}
                  >
                    <div style={{ fontSize: 11, color: 'var(--cc-muted)' }}>
                      Overall Readiness
                    </div>
                    <div
                      style={{ fontSize: 20, fontWeight: 700, marginTop: 2 }}
                    >
                      {Math.round(Number(studentDetail.overallReadiness ?? 0))}%
                    </div>
                  </div>
                  <div
                    style={{
                      padding: 12,
                      borderRadius: 8,
                      border: '1px solid var(--cc-border)',
                    }}
                  >
                    <div style={{ fontSize: 11, color: 'var(--cc-muted)' }}>
                      Roadmap Progress
                    </div>
                    <div
                      style={{ fontSize: 20, fontWeight: 700, marginTop: 2 }}
                    >
                      {studentDetail.roadmapCompletedTasks}/
                      {studentDetail.roadmapTotalTasks}{' '}
                      <span style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                        ({studentDetail.roadmapCompletionPercentage}%)
                      </span>
                    </div>
                  </div>
                </div>

                <div>
                  <h4
                    style={{ fontSize: 14, fontWeight: 600, marginBottom: 8 }}
                  >
                    Assessment Attempts ({studentDetail.attempts?.length ?? 0})
                  </h4>
                  {!studentDetail.attempts?.length ? (
                    <p className="portal-subtitle">
                      No completed assessments yet.
                    </p>
                  ) : (
                    <div style={{ display: 'grid', gap: 8 }}>
                      {studentDetail.attempts.map((a) => (
                        <div
                          key={a.assessmentId}
                          style={{
                            padding: 10,
                            borderRadius: 8,
                            border: '1px solid var(--cc-border)',
                            display: 'flex',
                            justifyContent: 'space-between',
                            alignItems: 'center',
                            flexWrap: 'wrap',
                            gap: 8,
                            fontSize: 12,
                          }}
                        >
                          <div>
                            <strong>{a.assessmentType}</strong> · {a.status}
                            {a.completedAt && (
                              <span style={{ color: 'var(--cc-muted)' }}>
                                {' '}
                                · {new Date(a.completedAt).toLocaleString()}
                              </span>
                            )}
                          </div>
                          <div style={{ display: 'flex', gap: 10 }}>
                            <span>
                              MCQ:{' '}
                              <strong>
                                {Math.round(Number(a.mcqScore ?? 0))}%
                              </strong>
                            </span>
                            <span>
                              Coding:{' '}
                              <strong>
                                {Math.round(Number(a.codingScore ?? 0))}%
                              </strong>
                            </span>
                            <span>
                              Readiness:{' '}
                              <strong>
                                {Math.round(Number(a.readinessScore ?? 0))}%
                              </strong>
                            </span>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <div>
                  <h4
                    style={{ fontSize: 14, fontWeight: 600, marginBottom: 8 }}
                  >
                    Topic-Level Skill Gaps (
                    {studentDetail.topicProgress?.length ?? 0})
                  </h4>
                  {!studentDetail.topicProgress?.length ? (
                    <p className="portal-subtitle">
                      No topic skill gap data available yet.
                    </p>
                  ) : (
                    <div style={{ display: 'grid', gap: 8 }}>
                      {studentDetail.topicProgress.map((tp) => (
                        <div
                          key={tp.topicId}
                          style={{
                            padding: 10,
                            borderRadius: 8,
                            border: '1px solid var(--cc-border)',
                            display: 'flex',
                            justifyContent: 'space-between',
                            alignItems: 'center',
                            flexWrap: 'wrap',
                            gap: 8,
                            fontSize: 12,
                          }}
                        >
                          <div>
                            <strong>{tp.topicName}</strong>{' '}
                            <span style={{ color: 'var(--cc-muted)' }}>
                              ({tp.technologyName})
                            </span>
                          </div>
                          <div
                            style={{
                              display: 'flex',
                              alignItems: 'center',
                              gap: 10,
                            }}
                          >
                            <span>
                              {Math.round(Number(tp.baselinePercentage ?? 0))}%
                              {' → '}
                              <strong>
                                {Math.round(Number(tp.latestPercentage ?? 0))}%
                              </strong>
                            </span>
                            <StatusBadge
                              tone={
                                tp.performanceLevel === 'STRONG'
                                  ? 'green'
                                  : tp.performanceLevel === 'AVERAGE'
                                    ? 'blue'
                                    : 'red'
                              }
                            >
                              {tp.performanceLevel}
                            </StatusBadge>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <div>
                  <h4
                    style={{ fontSize: 14, fontWeight: 600, marginBottom: 8 }}
                  >
                    Violation History ({studentDetail.violations?.length ?? 0})
                  </h4>
                  {!studentDetail.violations?.length ? (
                    <p className="portal-subtitle">No violations recorded.</p>
                  ) : (
                    <div style={{ display: 'grid', gap: 8 }}>
                      {studentDetail.violations.map((v) => (
                        <div
                          key={v.violationId}
                          style={{
                            padding: 10,
                            borderRadius: 8,
                            border: '1px solid var(--cc-border)',
                            display: 'flex',
                            justifyContent: 'space-between',
                            alignItems: 'center',
                            flexWrap: 'wrap',
                            gap: 8,
                            fontSize: 12,
                          }}
                        >
                          <div>
                            <strong>{v.violationType}</strong> · Strike{' '}
                            {v.strikeNumber}
                            {v.loggedAt && (
                              <span style={{ color: 'var(--cc-muted)' }}>
                                {' '}
                                · {new Date(v.loggedAt).toLocaleString()}
                              </span>
                            )}
                          </div>
                          {v.snapshotData && (
                            <button
                              type="button"
                              className="cc-btn cc-btn--sm cc-btn--outline"
                              onClick={() => setSelectedSnapshot(v)}
                            >
                              View Snapshot
                            </button>
                          )}
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </>
            )}
          </div>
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
              : activeTab === 'violations'
                ? 'Proctoring Violations'
                : 'Manage Students'}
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
            <button
              type="button"
              className={`cc-btn ${activeTab === 'students' ? 'cc-btn--navy' : 'cc-btn--outline'}`}
              onClick={() => setActiveTab('students')}
            >
              Students ({filteredStudents.length})
            </button>
          </div>
        </div>

        {actionMessage && (
          <div
            style={{
              padding: '10px 14px',
              marginBottom: 14,
              borderRadius: 8,
              background: 'var(--cc-green-bg)',
              border: '1px solid var(--cc-green-accent)',
              color: 'var(--cc-green-text)',
              fontSize: 13,
              fontWeight: 500,
            }}
          >
            {actionMessage}
          </div>
        )}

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
                      <button
                        type="button"
                        onClick={() => openStudentDetail(student.userId)}
                        style={{
                          background: 'none',
                          border: 'none',
                          padding: 0,
                          font: 'inherit',
                          fontWeight: 600,
                          fontSize: 14,
                          color: 'var(--cc-blue)',
                          cursor: 'pointer',
                          textAlign: 'left',
                        }}
                      >
                        {student.studentName}
                      </button>{' '}
                      <span style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                        ({student.email})
                      </span>
                    </div>
                    <div
                      style={{ display: 'flex', alignItems: 'center', gap: 8 }}
                    >
                      <StatusBadge
                        tone={
                          student.status === 'Needs Practice' ? 'grey' : 'blue'
                        }
                      >
                        {student.status}
                      </StatusBadge>
                      {student.userId && (
                        <button
                          type="button"
                          className="cc-btn cc-btn--sm cc-btn--outline"
                          onClick={() => openStudentDetail(student.userId)}
                        >
                          View Details
                        </button>
                      )}
                    </div>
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
        ) : activeTab === 'violations' ? (
          filteredViolations.length === 0 ? (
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
                        <span
                          style={{ fontSize: 12, color: 'var(--cc-muted)' }}
                        >
                          · {new Date(v.loggedAt).toLocaleString()}
                        </span>
                      )}
                    </div>
                  </div>
                  <div
                    style={{ display: 'flex', alignItems: 'center', gap: 10 }}
                  >
                    <StatusBadge tone="red">
                      Strike {v.strikeNumber}
                    </StatusBadge>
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
          )
        ) : filteredStudents.length === 0 ? (
          <p className="portal-subtitle">No matching students found.</p>
        ) : (
          <div style={{ display: 'grid', gap: 12 }}>
            {filteredStudents.map((s) => {
              const isConfirming = confirmAction?.userId === s.userId
              const isBusy = busyUserId === s.userId
              return (
                <div
                  key={s.userId}
                  style={{
                    padding: 14,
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
                    <button
                      type="button"
                      onClick={() => openStudentDetail(s.userId)}
                      style={{
                        background: 'none',
                        border: 'none',
                        padding: 0,
                        font: 'inherit',
                        fontWeight: 600,
                        fontSize: 14,
                        color: 'var(--cc-blue)',
                        cursor: 'pointer',
                        textAlign: 'left',
                      }}
                    >
                      {s.fullName}
                    </button>{' '}
                    <span
                      style={{
                        fontWeight: 400,
                        fontSize: 12,
                        color: 'var(--cc-muted)',
                      }}
                    >
                      ({s.email})
                    </span>
                    <div
                      style={{
                        display: 'flex',
                        gap: 10,
                        flexWrap: 'wrap',
                        fontSize: 12,
                        color: 'var(--cc-muted)',
                        marginTop: 4,
                      }}
                    >
                      {s.prnRollNo && <span>PRN: {s.prnRollNo}</span>}
                      <span>Track: {s.careerName}</span>
                      <span>Assessments: {s.assessmentCount}</span>
                      {s.createdAt && (
                        <span>
                          Joined: {new Date(s.createdAt).toLocaleDateString()}
                        </span>
                      )}
                    </div>
                  </div>
                  <div
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 8,
                      flexWrap: 'wrap',
                    }}
                  >
                    {isConfirming ? (
                      <>
                        <span
                          style={{
                            fontSize: 12,
                            color: 'var(--cc-red-text)',
                            fontWeight: 600,
                          }}
                        >
                          {confirmAction.type === 'reset'
                            ? 'Reset all progress?'
                            : 'Delete permanently?'}
                        </span>
                        <button
                          type="button"
                          className={`cc-btn cc-btn--sm ${confirmAction.type === 'delete' ? 'cc-btn--danger' : 'cc-btn--navy'}`}
                          disabled={isBusy}
                          onClick={() =>
                            handleStudentAction(
                              s.userId,
                              confirmAction.type,
                              s.email
                            )
                          }
                        >
                          {isBusy ? 'Working...' : 'Confirm'}
                        </button>
                        <button
                          type="button"
                          className="cc-btn cc-btn--sm cc-btn--outline"
                          disabled={isBusy}
                          onClick={() => setConfirmAction(null)}
                        >
                          Cancel
                        </button>
                      </>
                    ) : (
                      <>
                        <button
                          type="button"
                          className="cc-btn cc-btn--sm cc-btn--outline"
                          onClick={() => openStudentDetail(s.userId)}
                        >
                          View Details
                        </button>
                        <button
                          type="button"
                          className="cc-btn cc-btn--sm cc-btn--outline"
                          onClick={() =>
                            setConfirmAction({
                              userId: s.userId,
                              type: 'reset',
                              email: s.email,
                            })
                          }
                        >
                          Reset Progress
                        </button>
                        <button
                          type="button"
                          className="cc-btn cc-btn--sm cc-btn--danger-outline"
                          onClick={() =>
                            setConfirmAction({
                              userId: s.userId,
                              type: 'delete',
                              email: s.email,
                            })
                          }
                        >
                          Delete User
                        </button>
                      </>
                    )}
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
