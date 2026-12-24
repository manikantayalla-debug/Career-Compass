import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function AdminContent() {
  const navigate = useNavigate()
  const [careers, setCareers] = useState([])
  const [content, setContent] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [activeTab, setActiveTab] = useState('mcq')
  const [search, setSearch] = useState('')
  const [togglingKey, setTogglingKey] = useState('')

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    let cancelled = false
    const headers = { Authorization: `Bearer ${token}` }

    Promise.all([
      fetch('/api/careers', { headers }),
      fetch('/api/admin/content', { headers }),
    ])
      .then(async ([careersRes, contentRes]) => {
        if (careersRes.status === 401 || contentRes.status === 401) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          localStorage.removeItem('cc_onboarding_complete')
          navigate('/login', { replace: true })
          return
        }
        if (contentRes.status === 403) {
          navigate('/', { replace: true })
          return
        }
        if (careersRes.ok) {
          const data = await careersRes.json().catch(() => [])
          if (!cancelled) setCareers(Array.isArray(data) ? data : [])
        }
        if (contentRes.ok) {
          const payload = await contentRes.json().catch(() => null)
          if (!cancelled) setContent(payload)
        } else if (!cancelled) {
          setError('Unable to load question bank.')
        }
      })
      .catch(() => {
        if (!cancelled) setError('Unable to reach server. Please try again.')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [navigate])

  async function handleToggleQuestion(type, id) {
    const token = localStorage.getItem('cc_token')
    if (!token) return
    const key = `${type}-${id}`
    setTogglingKey(key)
    setError('')
    try {
      const res = await fetch(`/api/admin/questions/${type}/${id}/toggle`, {
        method: 'PATCH',
        headers: { Authorization: `Bearer ${token}` },
      })
      if (!res.ok) {
        setError('Failed to update question status.')
        return
      }
      const updated = await res.json()
      setContent((prev) => {
        if (!prev) return prev
        if (type === 'mcq') {
          const mcqQuestions = prev.mcqQuestions.map((q) =>
            q.questionId === updated.questionId ? updated : q
          )
          return {
            ...prev,
            mcqQuestions,
            activeMcqCount: mcqQuestions.filter((q) => q.active).length,
          }
        }
        const codingQuestions = prev.codingQuestions.map((q) =>
          q.codingId === updated.codingId ? updated : q
        )
        return {
          ...prev,
          codingQuestions,
          activeCodingCount: codingQuestions.filter((q) => q.active).length,
        }
      })
    } catch {
      setError('Unable to reach server while updating question.')
    } finally {
      setTogglingKey('')
    }
  }

  const query = search.trim().toLowerCase()
  const filteredMcqs = (content?.mcqQuestions || []).filter(
    (q) =>
      !query ||
      q.questionText.toLowerCase().includes(query) ||
      q.technologyName.toLowerCase().includes(query) ||
      q.topicName.toLowerCase().includes(query)
  )
  const filteredCoding = (content?.codingQuestions || []).filter(
    (q) =>
      !query ||
      q.title.toLowerCase().includes(query) ||
      q.technologyName.toLowerCase().includes(query) ||
      q.topicName.toLowerCase().includes(query)
  )

  return (
    <PortalLayout portal="admin" variant="compact">
      <PortalHeader
        barTitle="Content Management"
        title="Content Management"
        subtitle="Manage career tracks, technologies, and active assessment questions."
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

      <section className="cc-card" style={{ padding: 24 }}>
        <h2 style={{ fontSize: 18, fontWeight: 600, marginBottom: 14 }}>
          Career Tracks &amp; Technologies
        </h2>

        {loading ? (
          <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
            Loading career tracks...
          </p>
        ) : careers.length === 0 ? (
          <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
            No career tracks loaded. Make sure you are signed in and the backend
            is running.
          </p>
        ) : (
          <div style={{ display: 'grid', gap: 16 }}>
            {careers.map((career) => (
              <div
                key={career.id}
                style={{
                  padding: 16,
                  borderRadius: 8,
                  border: '1px solid var(--cc-border)',
                }}
              >
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    marginBottom: 8,
                  }}
                >
                  <h3 style={{ fontSize: 16, fontWeight: 600 }}>
                    {career.name}
                  </h3>
                  <StatusBadge tone="blue">{career.type}</StatusBadge>
                </div>
                <p
                  style={{
                    fontSize: 13,
                    color: 'var(--cc-muted)',
                    marginBottom: 12,
                  }}
                >
                  {career.description}
                </p>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                  {career.technologies?.map((tech) => (
                    <StatusBadge key={tech.id} tone="grey">
                      {tech.name}
                    </StatusBadge>
                  ))}
                </div>
              </div>
            ))}
          </div>
        )}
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
          <div>
            <h2 style={{ fontSize: 18, fontWeight: 600 }}>Question Bank</h2>
            {content && (
              <p
                style={{ fontSize: 13, color: 'var(--cc-muted)', marginTop: 4 }}
              >
                MCQ: {content.activeMcqCount}/{content.totalMcqCount} active ·
                Coding: {content.activeCodingCount}/{content.totalCodingCount}{' '}
                active
              </p>
            )}
          </div>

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
              className="cc-input"
              placeholder="Filter by tech, topic, or title..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              style={{ width: 240, padding: '8px 12px', fontSize: 13 }}
            />
            <button
              type="button"
              className={`cc-btn ${activeTab === 'mcq' ? 'cc-btn--navy' : 'cc-btn--outline'}`}
              onClick={() => setActiveTab('mcq')}
            >
              MCQ ({filteredMcqs.length})
            </button>
            <button
              type="button"
              className={`cc-btn ${activeTab === 'coding' ? 'cc-btn--navy' : 'cc-btn--outline'}`}
              onClick={() => setActiveTab('coding')}
            >
              Coding ({filteredCoding.length})
            </button>
          </div>
        </div>

        {loading ? (
          <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
            Loading question bank...
          </p>
        ) : activeTab === 'mcq' ? (
          filteredMcqs.length === 0 ? (
            <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
              No matching MCQ questions found.
            </p>
          ) : (
            <div style={{ display: 'grid', gap: 10 }}>
              {filteredMcqs.map((q) => (
                <div
                  key={q.questionId}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    padding: '12px 16px',
                    borderRadius: 8,
                    border: '1px solid var(--cc-border)',
                    gap: 12,
                    flexWrap: 'wrap',
                  }}
                >
                  <div style={{ flex: 1, minWidth: 240 }}>
                    <div style={{ fontSize: 14, fontWeight: 600 }}>
                      {q.questionText}
                    </div>
                    <div
                      style={{
                        fontSize: 12,
                        color: 'var(--cc-muted)',
                        marginTop: 4,
                      }}
                    >
                      {q.technologyName} · {q.topicName} · {q.difficulty} ·{' '}
                      {q.points} pt
                    </div>
                  </div>
                  <div
                    style={{ display: 'flex', alignItems: 'center', gap: 10 }}
                  >
                    <StatusBadge tone={q.active ? 'green' : 'grey'}>
                      {q.active ? 'Active' : 'Inactive'}
                    </StatusBadge>
                    <button
                      type="button"
                      className="cc-btn cc-btn--outline"
                      disabled={togglingKey === `mcq-${q.questionId}`}
                      onClick={() => handleToggleQuestion('mcq', q.questionId)}
                      style={{ padding: '6px 12px', fontSize: 12 }}
                    >
                      {q.active ? 'Disable' : 'Enable'}
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )
        ) : filteredCoding.length === 0 ? (
          <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
            No matching coding problems found.
          </p>
        ) : (
          <div style={{ display: 'grid', gap: 10 }}>
            {filteredCoding.map((q) => (
              <div
                key={q.codingId}
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  padding: '12px 16px',
                  borderRadius: 8,
                  border: '1px solid var(--cc-border)',
                  gap: 12,
                  flexWrap: 'wrap',
                }}
              >
                <div style={{ flex: 1, minWidth: 240 }}>
                  <div style={{ fontSize: 14, fontWeight: 600 }}>{q.title}</div>
                  <div
                    style={{
                      fontSize: 12,
                      color: 'var(--cc-muted)',
                      marginTop: 4,
                    }}
                  >
                    {q.technologyName} · {q.topicName} · {q.difficulty} ·{' '}
                    {q.points} pts
                  </div>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <StatusBadge tone={q.active ? 'green' : 'grey'}>
                    {q.active ? 'Active' : 'Inactive'}
                  </StatusBadge>
                  <button
                    type="button"
                    className="cc-btn cc-btn--outline"
                    disabled={togglingKey === `coding-${q.codingId}`}
                    onClick={() => handleToggleQuestion('coding', q.codingId)}
                    style={{ padding: '6px 12px', fontSize: 12 }}
                  >
                    {q.active ? 'Disable' : 'Enable'}
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </PortalLayout>
  )
}
