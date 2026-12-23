import { useEffect, useState } from 'react'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function AdminContent() {
  const [careers, setCareers] = useState([])
  const [loading, setLoading] = useState(() =>
    Boolean(localStorage.getItem('cc_token'))
  )

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      return
    }
    let cancelled = false
    fetch('/api/careers', {
      headers: { Authorization: `Bearer ${token}` },
    })
      .then((res) => (res.ok ? res.json() : []))
      .then((data) => {
        if (!cancelled) setCareers(Array.isArray(data) ? data : [])
      })
      .catch(() => {})
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  return (
    <PortalLayout portal="admin" variant="compact">
      <PortalHeader
        barTitle="Content Management"
        title="Content Management"
        subtitle="View and manage career tracks and associated technologies."
      />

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
    </PortalLayout>
  )
}
