import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatusBadge from '../components/StatusBadge.jsx'
import { careerSelectionData } from '../data/mockData.js'

export default function CareerSelection({ data = careerSelectionData }) {
  const navigate = useNavigate()

  // Store which career card and technologies the student picked
  const [selectedCareerId, setSelectedCareerId] = useState(data.careers[0].id)
  const [selectedTechs, setSelectedTechs] = useState([
    'HTML & CSS',
    'JavaScript',
  ])

  // Find the full career object for the selected ID
  const currentCareer =
    data.careers.find((career) => career.id === selectedCareerId) ||
    data.careers[0]

  // Switch career and auto-select its first 2 technologies
  function handleCareerSelect(career) {
    setSelectedCareerId(career.id)
    setSelectedTechs(career.technologies.slice(0, 2))
  }

  // Add or remove a technology when clicked
  function handleTechToggle(techName) {
    if (selectedTechs.includes(techName)) {
      setSelectedTechs(selectedTechs.filter((item) => item !== techName))
    } else {
      setSelectedTechs([...selectedTechs, techName])
    }
  }

  // Later, send selectedCareerId + selectedTechs to your backend API here
  function handleSaveAndStart() {
    navigate('/assessment/mcq')
  }

  return (
    <PortalLayout portal="student">
      <PortalHeader
        barTitle="My Career"
        title="Career & Technology Selection"
        subtitle="Choose your target career track and technologies to personalize your assessment."
        rightType="avatar"
      />

      {/* Summary banner showing current choice */}
      <section
        className="cc-card--soft"
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          gap: 16,
        }}
      >
        <div>
          <h2 className="cc-section-title">
            Selected Career: {currentCareer.name}
          </h2>
          <p className="portal-subtitle" style={{ marginTop: 4 }}>
            {selectedTechs.length} technologies selected for your baseline
            assessment.
          </p>
        </div>
        <StatusBadge tone="blue">{currentCareer.category}</StatusBadge>
      </section>

      {/* Step 1: Career Track Cards */}
      <section style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <h2 className="cc-section-title">1. Choose a Career Track</h2>

        <div className="cc-grid-2">
          {data.careers.map((career) => {
            const isSelected = career.id === selectedCareerId
            return (
              <button
                key={career.id}
                type="button"
                onClick={() => handleCareerSelect(career)}
                className={`career-option-card${isSelected ? ' selected' : ''}`}
              >
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    width: '100%',
                  }}
                >
                  <span
                    style={{
                      fontSize: 16,
                      fontWeight: 600,
                      color: 'var(--cc-text)',
                    }}
                  >
                    {career.name}
                  </span>
                  <StatusBadge tone={isSelected ? 'blue' : 'grey'}>
                    {isSelected ? 'Selected' : career.category}
                  </StatusBadge>
                </div>
                <p
                  style={{
                    fontSize: 13,
                    lineHeight: '20px',
                    color: 'var(--cc-muted)',
                  }}
                >
                  {career.description}
                </p>
              </button>
            )
          })}
        </div>
      </section>

      {/* Step 2: Technology Chips */}
      <section
        className="cc-card"
        style={{
          padding: 24,
          display: 'flex',
          flexDirection: 'column',
          gap: 16,
        }}
      >
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 12,
          }}
        >
          <div>
            <h2 className="cc-section-title">2. Select Technologies</h2>
            <p className="portal-subtitle">
              Pick the technologies you want to practice for{' '}
              {currentCareer.name}.
            </p>
          </div>
          <StatusBadge tone="grey">{selectedTechs.length} selected</StatusBadge>
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10 }}>
          {currentCareer.technologies.map((tech) => {
            const isActive = selectedTechs.includes(tech)
            return (
              <button
                key={tech}
                type="button"
                onClick={() => handleTechToggle(tech)}
                className={`cc-btn cc-btn--sm ${isActive ? 'cc-btn--blue' : 'cc-btn--outline'}`}
              >
                {tech}
              </button>
            )
          })}
        </div>

        <div
          style={{
            display: 'flex',
            justifyContent: 'flex-end',
            gap: 12,
            paddingTop: 14,
            borderTop: '1px solid var(--cc-border)',
          }}
        >
          <button
            type="button"
            className="cc-btn cc-btn--outline"
            onClick={() => navigate('/dashboard')}
          >
            Back to Dashboard
          </button>
          <button
            type="button"
            className="cc-btn cc-btn--navy"
            onClick={handleSaveAndStart}
          >
            Save & Start Assessment
          </button>
        </div>
      </section>
    </PortalLayout>
  )
}
