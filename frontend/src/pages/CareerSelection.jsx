import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function CareerSelection() {
  const navigate = useNavigate()
  const location = useLocation()
  const [careers, setCareers] = useState([])
  const [selectedCareerId, setSelectedCareerId] = useState(null)
  const [selectedTechIds, setSelectedTechIds] = useState([])
  const [onboardingComplete, setOnboardingComplete] = useState(
    localStorage.getItem('cc_onboarding_complete') === 'true'
  )
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(location.state?.onboardingNotice || '')

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    let cancelled = false
    async function load() {
      try {
        const headers = { Authorization: `Bearer ${token}` }
        const [careersRes, selectionRes] = await Promise.all([
          fetch('/api/careers', { headers }),
          fetch('/api/careers/selection', { headers }),
        ])

        if (careersRes.status === 401 || selectionRes.status === 401) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          navigate('/login', { replace: true })
          return
        }

        if (!careersRes.ok) {
          throw new Error('Failed to load career tracks')
        }

        const careerList = await careersRes.json()
        const existing = selectionRes.ok ? await selectionRes.json() : null

        if (cancelled) return
        setCareers(careerList)

        if (existing?.onboardingComplete && existing.careerId) {
          localStorage.setItem('cc_onboarding_complete', 'true')
          setOnboardingComplete(true)
          setSelectedCareerId(existing.careerId)
          setSelectedTechIds(
            existing.selectedTechnologies?.map((t) => t.id) || []
          )
        } else if (careerList.length > 0) {
          localStorage.setItem('cc_onboarding_complete', 'false')
          setOnboardingComplete(false)
          setSelectedCareerId(careerList[0].id)
          setSelectedTechIds(
            careerList[0].technologies.slice(0, 2).map((t) => t.id)
          )
        }
      } catch (err) {
        if (!cancelled) {
          setError(err.message || 'Unable to load career options')
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    load()
    return () => {
      cancelled = true
    }
  }, [navigate])

  const currentCareer =
    careers.find((career) => career.id === selectedCareerId) || careers[0]

  function handleCareerSelect(career) {
    setError('')
    setSelectedCareerId(career.id)
    setSelectedTechIds(career.technologies.slice(0, 2).map((t) => t.id))
  }

  function handleTechToggle(techId) {
    setError('')
    if (selectedTechIds.includes(techId)) {
      setSelectedTechIds(selectedTechIds.filter((id) => id !== techId))
    } else {
      setSelectedTechIds([...selectedTechIds, techId])
    }
  }

  async function handleSaveAndStart() {
    if (!currentCareer || selectedTechIds.length === 0) {
      setError('Please select at least one technology before continuing.')
      return
    }

    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    setSaving(true)
    setError('')
    try {
      const res = await fetch('/api/careers/selection', {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          careerId: currentCareer.id,
          technologyIds: selectedTechIds,
        }),
      })
      const data = await res.json().catch(() => ({}))
      if (!res.ok) {
        setError(data.message || 'Unable to save your selection')
        return
      }
      localStorage.setItem('cc_onboarding_complete', 'true')
      setOnboardingComplete(true)
      navigate('/assessment/mcq')
    } catch {
      setError('Unable to reach server. Please try again.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <PortalLayout portal="student">
      <PortalHeader
        barTitle="My Career"
        title="Career & Technology Selection"
        subtitle="Choose your target career track and technologies to personalize your assessment."
        rightType="avatar"
        profile={{
          career: currentCareer?.name || '',
        }}
      />

      {loading ? (
        <section className="cc-card" style={{ padding: 24 }}>
          <p className="portal-subtitle">Loading career tracks...</p>
        </section>
      ) : !currentCareer ? (
        <section className="cc-card" style={{ padding: 24 }}>
          <p className="error" role="alert">
            {error || 'No career tracks available.'}
          </p>
        </section>
      ) : (
        <>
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
                {selectedTechIds.length} technologies selected for your baseline
                assessment.
              </p>
            </div>
            <StatusBadge tone="blue">{currentCareer.careerType}</StatusBadge>
          </section>

          <section
            style={{ display: 'flex', flexDirection: 'column', gap: 12 }}
          >
            <h2 className="cc-section-title">1. Choose a Career Track</h2>

            <div className="cc-grid-2">
              {careers.map((career) => {
                const isSelected = career.id === currentCareer.id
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
                        {isSelected ? 'Selected' : career.careerType}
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
              <StatusBadge tone="grey">
                {selectedTechIds.length} selected
              </StatusBadge>
            </div>

            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10 }}>
              {currentCareer.technologies.map((tech) => {
                const isActive = selectedTechIds.includes(tech.id)
                return (
                  <button
                    key={tech.id}
                    type="button"
                    onClick={() => handleTechToggle(tech.id)}
                    className={`cc-btn cc-btn--sm ${isActive ? 'cc-btn--blue' : 'cc-btn--outline'}`}
                  >
                    {tech.name}
                  </button>
                )
              })}
            </div>

            {error && (
              <p className="error" role="alert">
                {error}
              </p>
            )}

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
                onClick={() => {
                  if (!onboardingComplete) {
                    setError(
                      'Please save your Career & Technology Selection first before going to Dashboard.'
                    )
                    return
                  }
                  navigate('/')
                }}
              >
                Back to Dashboard
              </button>
              <button
                type="button"
                className="cc-btn cc-btn--navy cc-btn--reactive"
                disabled={saving}
                onClick={handleSaveAndStart}
              >
                {saving ? 'Saving...' : 'Save & Start Assessment'}
              </button>
            </div>
          </section>
        </>
      )}
    </PortalLayout>
  )
}
