import { useState } from 'react'
import { Link } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'
import { studentDashboardData } from '../data/mockData.js'

const INITIAL_MODULES = studentDashboardData.recommendedLearning.map(
  (topic, idx) => ({
    ...topic,
    duration: `${30 + idx * 15} mins`,
    completed: idx === 3,
  })
)

export default function LearningPractice() {
  const [modules, setModules] = useState(INITIAL_MODULES)
  const [filter, setFilter] = useState('all')

  const completedCount = modules.filter((m) => m.completed).length
  const progressPct = Math.round((completedCount / modules.length) * 100)

  const visibleModules = modules.filter((m) => {
    if (filter === 'completed') return m.completed
    if (filter === 'pending') return !m.completed
    return true
  })

  const storedUser = (() => {
    try {
      return JSON.parse(localStorage.getItem('cc_user') || 'null')
    } catch {
      return null
    }
  })()
  const studentName = storedUser?.fullName || studentDashboardData.studentName

  function toggleModule(id) {
    setModules((prev) =>
      prev.map((m) => (m.id === id ? { ...m, completed: !m.completed } : m))
    )
  }

  return (
    <PortalLayout portal="student" variant="compact">
      <PortalHeader
        barTitle="Learning & Practice"
        title="Learning & Practice"
        subtitle="Complete targeted modules to close your identified skill gaps."
        rightType="avatar"
        profile={{
          name: studentName,
          email: storedUser?.email || 'student@careercompass.edu',
          career: studentDashboardData.stats[0].value,
        }}
        largeSubtitle
      />

      <section className="cc-card" style={{ padding: 20, marginBottom: 20 }}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: 12,
            marginBottom: 10,
          }}
        >
          <div>
            <h2 style={{ fontSize: 16, fontWeight: 600 }}>
              Module Completion ({completedCount}/{modules.length})
            </h2>
            <p style={{ fontSize: 13, color: 'var(--cc-muted)' }}>
              Mark modules complete as you finish practicing, then take a
              reassessment.
            </p>
          </div>
          <Link to="/reassessment" className="cc-btn cc-btn--outline">
            Proceed to Reassessment
          </Link>
        </div>
        <ProgressBar value={progressPct} size="lg" tone="navy" />
      </section>

      <div style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
        {['all', 'pending', 'completed'].map((tab) => (
          <button
            key={tab}
            type="button"
            onClick={() => setFilter(tab)}
            className={`cc-btn cc-btn--sm ${
              filter === tab ? 'cc-btn--navy' : 'cc-btn--outline'
            }`}
          >
            {tab === 'all'
              ? 'All Modules'
              : tab === 'pending'
                ? 'In Progress'
                : 'Completed'}
          </button>
        ))}
      </div>

      <section className="cc-grid-2">
        {visibleModules.map((mod) => (
          <article
            key={mod.id}
            className="cc-card"
            style={{
              padding: 20,
              display: 'flex',
              flexDirection: 'column',
              justifyContent: 'space-between',
              gap: 14,
            }}
          >
            <div>
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  marginBottom: 8,
                }}
              >
                <StatusBadge tone={mod.completed ? 'blue' : 'grey'}>
                  {mod.completed ? 'Completed' : mod.duration}
                </StatusBadge>
              </div>
              <h3 style={{ fontSize: 16, fontWeight: 600, marginBottom: 6 }}>
                {mod.title}
              </h3>
              <p
                style={{
                  fontSize: 13,
                  color: 'var(--cc-muted)',
                  lineHeight: 1.5,
                }}
              >
                {mod.description}
              </p>
            </div>

            <button
              type="button"
              onClick={() => toggleModule(mod.id)}
              className={`cc-btn cc-btn--full ${
                mod.completed ? 'cc-btn--outline' : 'cc-btn--navy'
              }`}
            >
              {mod.completed ? 'Mark as Incomplete' : 'Mark as Completed'}
            </button>
          </article>
        ))}
      </section>
    </PortalLayout>
  )
}
