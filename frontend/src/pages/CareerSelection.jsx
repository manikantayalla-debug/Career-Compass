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
  const [locked, setLocked] = useState(false)
  const [showResetConfirm, setShowResetConfirm] = useState(false)
  const [resetting, setResetting] = useState(false)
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
          setLocked(Boolean(existing.locked))
          setSelectedCareerId(existing.careerId)
          setSelectedTechIds(
            existing.selectedTechnologies?.map((t) => t.id) || []
          )
        } else if (careerList.length > 0) {
          localStorage.setItem('cc_onboarding_complete', 'false')
          setOnboardingComplete(false)
          setLocked(false)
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
    if (locked) return
    setError('')
    setSelectedCareerId(career.id)
    setSelectedTechIds(career.technologies.slice(0, 2).map((t) => t.id))
  }

  function handleTechToggle(techId) {
    if (locked) return
    setError('')
    if (selectedTechIds.includes(techId)) {
      setSelectedTechIds(selectedTechIds.filter((id) => id !== techId))
    } else {
      setSelectedTechIds([...selectedTechIds, techId])
    }
  }

  async function handleResetCareer() {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }
    setResetting(true)
    setError('')
    try {
      const res = await fetch('/api/careers/selection', {
        method: 'DELETE',
        headers: { Authorization: `Bearer ${token}` },
      })
      if (!res.ok) {
        const data = await res.json().catch(() => ({}))
        setError(data.message || 'Unable to reset career track')
        return
      }
      localStorage.setItem('cc_onboarding_complete', 'false')
      setOnboardingComplete(false)
      setLocked(false)
      setShowResetConfirm(false)
      if (careers.length > 0) {
        setSelectedCareerId(careers[0].id)
        setSelectedTechIds(careers[0].technologies.slice(0, 2).map((t) => t.id))
      }
    } catch {
      setError('Unable to reach server. Please try again.')
    } finally {
      setResetting(false)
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
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              {locked && <StatusBadge tone="amber">Career Locked</StatusBadge>}
              <StatusBadge tone="blue">{currentCareer.careerType}</StatusBadge>
            </div>
          </section>

          {locked && (
            <section
              className="cc-card--soft"
              style={{
                padding: '14px 18px',
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                gap: 12,
              }}
            >
              <p className="portal-subtitle" style={{ margin: 0 }}>
                Your career track and technologies are locked because you have
                already started an assessment. Reset your career track to switch
                paths and start fresh.
              </p>
              <button
                type="button"
                className="cc-btn cc-btn--sm cc-btn--danger-outline"
                disabled={resetting}
                onClick={() => setShowResetConfirm(true)}
                style={{ flexShrink: 0 }}
              >
                Reset Career Track
              </button>
            </section>
          )}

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
                    disabled={locked}
                    onClick={() => handleCareerSelect(career)}
                    className={`career-option-card${isSelected ? ' selected' : ''}`}
                    style={
                      locked
                        ? {
                            opacity: isSelected ? 1 : 0.6,
                            cursor: 'not-allowed',
                          }
                        : undefined
                    }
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
                    disabled={locked}
                    onClick={() => handleTechToggle(tech.id)}
                    className={`cc-btn cc-btn--sm ${isActive ? 'cc-btn--blue' : 'cc-btn--outline'}`}
                    style={
                      locked
                        ? { cursor: 'not-allowed', opacity: isActive ? 1 : 0.6 }
                        : undefined
                    }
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
              {locked ? (
                <button
                  type="button"
                  className="cc-btn cc-btn--navy cc-btn--reactive"
                  onClick={() => navigate('/assessment/mcq')}
                >
                  Go to Assessment
                </button>
              ) : (
                <button
                  type="button"
                  className="cc-btn cc-btn--navy cc-btn--reactive"
                  disabled={saving}
                  onClick={handleSaveAndStart}
                >
                  {saving ? 'Saving...' : 'Save & Start Assessment'}
                </button>
              )}
            </div>
          </section>

          {showResetConfirm && (
            <div
              role="dialog"
              aria-modal="true"
              style={{
                position: 'fixed',
                inset: 0,
                background: 'rgba(15, 23, 42, 0.55)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                padding: 20,
                zIndex: 1000,
              }}
            >
              <div
                className="cc-card"
                style={{
                  width: '100%',
                  maxWidth: 460,
                  padding: 24,
                  display: 'grid',
                  gap: 16,
                }}
              >
                <div>
                  <h3 className="cc-section-title" style={{ marginBottom: 8 }}>
                    Reset Career Track?
                  </h3>
                  <p className="portal-subtitle" style={{ margin: 0 }}>
                    Resetting your career track will clear your current
                    assessment attempts, skill gap analysis, and personalized
                    roadmap so you can choose a new career and start fresh.
                  </p>
                </div>
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'flex-end',
                    gap: 10,
                  }}
                >
                  <button
                    type="button"
                    className="cc-btn cc-btn--outline"
                    disabled={resetting}
                    onClick={() => setShowResetConfirm(false)}
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    className="cc-btn cc-btn--danger"
                    disabled={resetting}
                    onClick={handleResetCareer}
                  >
                    {resetting ? 'Resetting...' : 'Yes, Reset Career'}
                  </button>
                </div>
              </div>
            </div>
          )}
        </>
      )}
    </PortalLayout>
  )
}
