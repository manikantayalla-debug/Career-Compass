import { Link } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatCard from '../components/StatCard.jsx'
import { studentDashboardData } from '../data/mockData.js'

import statCareerIcon from '../assets/icons/stat-career.svg'
import statAssessmentIcon from '../assets/icons/stat-assessment.svg'
import statSkillsIcon from '../assets/icons/stat-skills.svg'
import statRoadmapIcon from '../assets/icons/stat-roadmap.svg'
import checkWhiteIcon from '../assets/icons/check-white.svg'
import topicJsIcon from '../assets/icons/topic-js.svg'
import topicReactIcon from '../assets/icons/topic-react.svg'
import topicSqlIcon from '../assets/icons/topic-sql.svg'
import topicGitIcon from '../assets/icons/topic-git.svg'

const STAT_ICONS = {
  'stat-career': statCareerIcon,
  'stat-assessment': statAssessmentIcon,
  'stat-skills': statSkillsIcon,
  'stat-roadmap': statRoadmapIcon,
}

const TOPIC_ICONS = {
  'topic-js': topicJsIcon,
  'topic-react': topicReactIcon,
  'topic-sql': topicSqlIcon,
  'topic-git': topicGitIcon,
}

export default function Dashboard({ data = studentDashboardData }) {
  return (
    <PortalLayout portal="student" variant="compact">
      <PortalHeader
        barTitle="Dashboard"
        title={`Welcome back, ${data.studentName}!`}
        subtitle="Continue working towards your career goals."
        rightType="avatar"
        largeSubtitle
      />

      <section className="cc-grid-4">
        {data.stats.map((stat) => (
          <StatCard
            key={stat.id}
            label={stat.label}
            value={stat.value}
            caption={stat.caption}
            icon={STAT_ICONS[stat.icon]}
            isMediumValue={stat.isMediumValue}
            progress={stat.progress}
            tall
          />
        ))}
      </section>

      <section className="journey-card">
        <div className="journey-header">
          <div>
            <h2 className="cc-section-title">My Learning Journey</h2>
            <p className="portal-subtitle">{data.journey.subtitle}</p>
          </div>
          <span className="journey-count">{data.journey.summary}</span>
        </div>

        <div className="journey-steps">
          {data.journey.stages.map((stage) => {
            const stepClass =
              stage.state === 'done'
                ? 'journey-step journey-step--done'
                : stage.state === 'active'
                  ? 'journey-step journey-step--active'
                  : 'journey-step'

            const circleClass =
              stage.state === 'done'
                ? 'journey-circle journey-circle--done'
                : stage.state === 'active'
                  ? 'journey-circle journey-circle--active'
                  : 'journey-circle'

            return (
              <div key={stage.id} className={stepClass}>
                <div className={circleClass}>
                  {stage.state === 'done' ? (
                    <img src={checkWhiteIcon} alt="Completed" />
                  ) : (
                    <span>{stage.id}</span>
                  )}
                </div>
                <p className="journey-step-title">{stage.title}</p>
                <span
                  className={`journey-step-status${
                    stage.state === 'active'
                      ? ' journey-step-status--active'
                      : ''
                  }`}
                >
                  {stage.status}
                </span>
              </div>
            )
          })}
        </div>
      </section>

      <section style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
        <div>
          <h2 className="cc-section-title">Recommended Learning</h2>
          <p className="portal-subtitle" style={{ marginTop: 6 }}>
            Focus on these four skills to move closer to your Web Developer
            career.
          </p>
        </div>

        <div className="cc-grid-4">
          {data.recommendedLearning.map((topic) => (
            <article key={topic.id} className="topic-card">
              <div>
                <div className="topic-icon-box">
                  <img src={TOPIC_ICONS[topic.icon]} alt="" />
                </div>
                <h3 className="topic-card-title">{topic.title}</h3>
                <p className="topic-card-desc">{topic.description}</p>
              </div>
              <Link to="/learning" className="cc-btn cc-btn--navy cc-btn--full">
                Start Learning
              </Link>
            </article>
          ))}
        </div>
      </section>
    </PortalLayout>
  )
}
