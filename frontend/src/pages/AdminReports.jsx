import { useState } from 'react'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

const SAMPLE_REPORTS = [
  {
    id: 1,
    name: 'Aarav Sharma',
    email: 'aarav@example.edu',
    career: 'Full-Stack Web Developer',
    readiness: 78,
    status: 'On Track',
  },
  {
    id: 2,
    name: 'Priya Nair',
    email: 'priya@example.edu',
    career: 'Java Backend Engineer',
    readiness: 64,
    status: 'Needs Practice',
  },
  {
    id: 3,
    name: 'Rohan Kulkarni',
    email: 'rohan@example.edu',
    career: 'Data Scientist',
    readiness: 85,
    status: 'Job Ready',
  },
  {
    id: 4,
    name: 'Sneha Joshi',
    email: 'sneha@example.edu',
    career: 'Cloud & DevOps Engineer',
    readiness: 71,
    status: 'On Track',
  },
]

export default function AdminReports() {
  const [query, setQuery] = useState('')

  const filtered = SAMPLE_REPORTS.filter(
    (r) =>
      r.name.toLowerCase().includes(query.toLowerCase()) ||
      r.career.toLowerCase().includes(query.toLowerCase())
  )

  return (
    <PortalLayout portal="admin" variant="compact">
      <PortalHeader
        barTitle="Student Reports"
        title="Student Reports"
        subtitle="Review student assessment performance and readiness across tracks."
      />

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
          <h2 style={{ fontSize: 18, fontWeight: 600 }}>Readiness Summary</h2>
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search by student or track..."
            style={{
              padding: '8px 12px',
              borderRadius: 6,
              border: '1px solid var(--cc-border-input)',
              background: 'var(--cc-input-bg)',
              color: 'var(--cc-text)',
              fontSize: 13,
              minWidth: 240,
            }}
          />
        </div>

        <div style={{ display: 'grid', gap: 12 }}>
          {filtered.map((student) => (
            <div
              key={student.id}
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
                    {student.name}
                  </span>{' '}
                  <span style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                    ({student.email})
                  </span>
                </div>
                <StatusBadge
                  tone={student.status === 'Needs Practice' ? 'grey' : 'blue'}
                >
                  {student.status}
                </StatusBadge>
              </div>
              <div style={{ fontSize: 13, color: 'var(--cc-muted)' }}>
                Track: {student.career} · Readiness: {student.readiness}%
              </div>
              <ProgressBar value={student.readiness} size="sm" tone="navy" />
            </div>
          ))}
        </div>
      </section>
    </PortalLayout>
  )
}
