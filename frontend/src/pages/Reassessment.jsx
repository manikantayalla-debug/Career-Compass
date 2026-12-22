import { Link } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import StatusBadge from '../components/StatusBadge.jsx'
import { studentDashboardData } from '../data/mockData.js'

export default function Reassessment() {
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
        barTitle="Reassessment"
        title="Reassessment"
        subtitle="Retake the skill assessment after completing your practice modules to measure improvement."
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
          label="Baseline Score"
          value="72%"
          caption="Initial diagnostic score"
          tall
        />
        <StatCard
          label="Target Score"
          value="85%"
          caption="Recommended readiness goal"
          accent
          tall
        />
        <StatCard
          label="Attempts Used"
          value="1"
          caption="Unlimited practice attempts"
          tall
        />
        <StatCard
          label="Status"
          value="Ready"
          caption="Eligible for reassessment"
          isMediumValue
          tall
        />
      </section>

      <section className="cc-grid-2" style={{ marginTop: 20 }}>
        <article className="cc-card" style={{ padding: 24 }}>
          <div style={{ marginBottom: 10 }}>
            <StatusBadge tone="blue">Part 1 · MCQ</StatusBadge>
          </div>
          <h2 style={{ fontSize: 18, fontWeight: 600, marginBottom: 8 }}>
            Conceptual &amp; Technical MCQ
          </h2>
          <p
            style={{
              fontSize: 13,
              color: 'var(--cc-muted)',
              lineHeight: 1.6,
              marginBottom: 18,
            }}
          >
            Test your updated understanding of core concepts, debugging, and
            best practices in your selected technology stack.
          </p>
          <Link to="/assessment/mcq" className="cc-btn cc-btn--navy">
            Start MCQ Reassessment
          </Link>
        </article>

        <article className="cc-card" style={{ padding: 24 }}>
          <div style={{ marginBottom: 10 }}>
            <StatusBadge tone="blue">Part 2 · Coding</StatusBadge>
          </div>
          <h2 style={{ fontSize: 18, fontWeight: 600, marginBottom: 8 }}>
            Hands-On Coding Challenge
          </h2>
          <p
            style={{
              fontSize: 13,
              color: 'var(--cc-muted)',
              lineHeight: 1.6,
              marginBottom: 18,
            }}
          >
            Solve practical coding problems and verify your solutions against
            sample test cases.
          </p>
          <Link to="/assessment/coding" className="cc-btn cc-btn--navy">
            Start Coding Reassessment
          </Link>
        </article>
      </section>
    </PortalLayout>
  )
}
