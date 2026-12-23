import { Link } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

const RECENT_ACTIVITY = [
  {
    id: 1,
    student: 'Aarav Sharma',
    track: 'Full-Stack Web Developer',
    score: '78%',
    status: 'On Track',
  },
  {
    id: 2,
    student: 'Priya Nair',
    track: 'Java Backend Engineer',
    score: '64%',
    status: 'Needs Practice',
  },
  {
    id: 3,
    student: 'Rohan Kulkarni',
    track: 'Data Scientist',
    score: '85%',
    status: 'Job Ready',
  },
]

export default function AdminDashboard() {
  return (
    <PortalLayout portal="admin" variant="compact">
      <PortalHeader
        barTitle="Admin Dashboard"
        title="Admin Dashboard"
        subtitle="Monitor student readiness, career tracks, and assessment content."
      />

      <section className="cc-grid-4">
        <StatCard
          label="Active Students"
          value="124"
          caption="Enrolled this semester"
          tall
        />
        <StatCard
          label="Career Tracks"
          value="4"
          caption="Seeded in database"
          tall
        />
        <StatCard
          label="Avg. Readiness"
          value="73%"
          caption="Across all tracks"
          progress={73}
          accent
          tall
        />
        <StatCard
          label="Assessments Taken"
          value="89"
          caption="Baseline & reassessments"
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

        <div style={{ display: 'grid', gap: 12 }}>
          {RECENT_ACTIVITY.map((row) => (
            <div
              key={row.id}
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
                  {row.student}
                </div>
                <div style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                  {row.track}
                </div>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <span style={{ fontWeight: 600, fontSize: 14 }}>
                  {row.score}
                </span>
                <StatusBadge
                  tone={row.status === 'Needs Practice' ? 'grey' : 'blue'}
                >
                  {row.status}
                </StatusBadge>
              </div>
            </div>
          ))}
        </div>
      </section>
    </PortalLayout>
  )
}
