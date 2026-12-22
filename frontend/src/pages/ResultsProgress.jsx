import { Link } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import { studentDashboardData } from '../data/mockData.js'

const TOPIC_RESULTS = [
  { name: 'HTML / CSS & Accessibility', baseline: 76, latest: 84 },
  { name: 'JavaScript & Async Programming', baseline: 58, latest: 70 },
  { name: 'React Components & Hooks', baseline: 65, latest: 74 },
  { name: 'SQL & Relational Modeling', baseline: 54, latest: 62 },
]

export default function ResultsProgress() {
  const storedUser = (() => {
    try {
      return JSON.parse(localStorage.getItem('cc_user') || 'null')
    } catch {
      return null
    }
  })()
  const studentName = storedUser?.fullName || studentDashboardData.studentName

  return (
    <PortalLayout portal="student" variant="compact">
      <PortalHeader
        barTitle="Results & Progress"
        title="Results & Progress"
        subtitle="Track your assessment scores, topic mastery, and overall career readiness."
        rightType="avatar"
        profile={{
          name: studentName,
          email: storedUser?.email || 'student@careercompass.edu',
          career: studentDashboardData.stats[0].value,
        }}
        largeSubtitle
      />

      <section className="cc-grid-4">
        <StatCard
          label="Latest Score"
          value="72%"
          caption="Baseline assessment"
          accent
          tall
        />
        <StatCard
          label="Overall Readiness"
          value="70%"
          caption="Across 4 core topics"
          progress={70}
          tall
        />
        <StatCard
          label="Completed Steps"
          value="2 / 6"
          caption="Career roadmap milestones"
          tall
        />
        <StatCard
          label="Next Milestone"
          value="Skill Gap"
          caption="Close weak topic gaps"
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
          <h2 style={{ fontSize: 18, fontWeight: 600 }}>Topic-Wise Progress</h2>
          <Link to="/reassessment" className="cc-btn cc-btn--outline">
            Take Reassessment
          </Link>
        </div>

        <div style={{ display: 'grid', gap: 16 }}>
          {TOPIC_RESULTS.map((topic) => (
            <div key={topic.name} style={{ display: 'grid', gap: 6 }}>
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  fontSize: 14,
                  fontWeight: 500,
                }}
              >
                <span>{topic.name}</span>
                <span style={{ color: 'var(--cc-muted)' }}>
                  Baseline: {topic.baseline}% · Latest: {topic.latest}%
                </span>
              </div>
              <ProgressBar value={topic.latest} size="md" tone="navy" />
            </div>
          ))}
        </div>
      </section>
    </PortalLayout>
  )
}
