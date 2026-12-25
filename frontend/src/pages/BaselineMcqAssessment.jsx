import { useCallback, useEffect, useRef, useState } from 'react'
import { useSearchParams, useNavigate } from 'react-router-dom'
import AssessmentTopbar from '../components/AssessmentTopbar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'
import useProctoring from '../hooks/useProctoring.js'

function formatCountdown(msRemaining) {
  const totalSeconds = Math.max(0, Math.floor(msRemaining / 1000))
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
}

export default function BaselineMcqAssessment() {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const isReassessment = searchParams.get('mode') === 'reassessment'
  const [careerName, setCareerName] = useState('')
  const [hasInProgress, setHasInProgress] = useState(false)
  const [session, setSession] = useState(null)
  const [result, setResult] = useState(null)
  const [currentIndex, setCurrentIndex] = useState(0)
  const [answers, setAnswers] = useState({})
  const [viewedIds, setViewedIds] = useState([])
  const [timeLeftMs, setTimeLeftMs] = useState(20 * 60 * 1000)
  const [mcqDurationMinutes, setMcqDurationMinutes] = useState(20)
  const [loading, setLoading] = useState(true)
  const [wantsToStart, setWantsToStart] = useState(false)
  const [starting, setStarting] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  const submittingRef = useRef(false)
  const answersRef = useRef({})

  useEffect(() => {
    answersRef.current = answers
  }, [answers])

  const handleAutoSubmitRedirect = useCallback(() => {
    navigate('/', { replace: true })
  }, [navigate])

  const proctor = useProctoring({
    assessmentId: session?.assessmentId,
    enabled: Boolean(session && !submitting && !result),
    initialStrikes: session?.strikeCount || 0,
    maxStrikes: session?.maxStrikes || 3,
    onAutoSubmit: handleAutoSubmitRedirect,
  })

  const submitToBackend = useCallback(
    async (assessmentId, timedOut = false) => {
      if (submittingRef.current) return
      submittingRef.current = true
      setSubmitting(true)
      proctor.stopProctoring()

      const token = localStorage.getItem('cc_token')
      try {
        const res = await fetch(`/api/assessments/${assessmentId}/submit`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({
            answers: answersRef.current,
            timedOut,
          }),
        })
        const payload = await res.json().catch(() => ({}))
        if (!res.ok) {
          setError(payload.message || 'Unable to submit assessment')
          submittingRef.current = false
          setSubmitting(false)
          return
        }
        setResult(payload)
      } catch {
        setError('Unable to reach server while submitting.')
        submittingRef.current = false
        setSubmitting(false)
      }
    },
    [proctor]
  )

  // Only inspect career + existing status on mount; do NOT start the timer yet.
  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    let cancelled = false
    async function loadPrecheck() {
      try {
        const headers = { Authorization: `Bearer ${token}` }
        const [selectionRes, latestRes, limitsRes] = await Promise.all([
          fetch('/api/careers/selection', { headers }),
          fetch('/api/assessments/latest', { headers }),
          fetch('/api/assessments/time-limits', { headers }),
        ])
        if (selectionRes.status === 401 || latestRes.status === 401) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          localStorage.removeItem('cc_onboarding_complete')
          navigate('/login', { replace: true })
          return
        }
        if (limitsRes.ok) {
          const limits = await limitsRes.json().catch(() => null)
          if (!cancelled && limits?.mcqDurationMinutes) {
            setMcqDurationMinutes(limits.mcqDurationMinutes)
            setTimeLeftMs(limits.mcqDurationMinutes * 60 * 1000)
          }
        }
        if (selectionRes.ok) {
          const sel = await selectionRes.json()
          if (!cancelled) setCareerName(sel.careerName || '')
        }
        if (latestRes.ok) {
          const latest = await latestRes.json()
          if (!cancelled && latest.hasAssessment) {
            if (latest.status === 'IN_PROGRESS') {
              setHasInProgress(true)
            } else if (
              latest.codingScore == null ||
              Number(latest.codingScore) === 0
            ) {
              const resultRes = await fetch(
                `/api/assessments/${latest.assessmentId}/result`,
                { headers }
              )
              if (resultRes.ok && !cancelled) {
                setResult(await resultRes.json())
              }
            }
          }
        }
      } catch {
        if (!cancelled) {
          setError('Unable to reach server. Please try again.')
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    loadPrecheck()
    return () => {
      cancelled = true
    }
  }, [navigate])

  async function handleStartClick() {
    setError('')
    setStarting(true)
    try {
      await proctor.startProctoring()
      if (!document.fullscreenElement) {
        return
      }

      const token = localStorage.getItem('cc_token')
      const startEndpoint = isReassessment
        ? '/api/assessments/reassessment/start'
        : '/api/assessments/start'
      const res = await fetch(startEndpoint, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
      })
      if (res.status === 401) {
        proctor.stopProctoring()
        localStorage.removeItem('cc_token')
        localStorage.removeItem('cc_user')
        localStorage.removeItem('cc_onboarding_complete')
        navigate('/login', { replace: true })
        return
      }
      const data = await res.json().catch(() => ({}))
      if (!res.ok) {
        proctor.stopProctoring()
        setError(data.message || 'Unable to start assessment')
        return
      }
      setSession(data)
      setAnswers(data.savedAnswers || {})
      if (data.questions?.length > 0) {
        setViewedIds([data.questions[0].questionId])
      }
      if (data.expiresAt) {
        setTimeLeftMs(
          Math.max(0, new Date(data.expiresAt).getTime() - Date.now())
        )
      }
    } finally {
      setStarting(false)
    }
  }

  useEffect(() => {
    if (!session?.expiresAt || !proctor.proctorReady || result) return
    const targetMs = new Date(session.expiresAt).getTime()

    const timerId = window.setInterval(() => {
      const remaining = Math.max(0, targetMs - Date.now())
      setTimeLeftMs(remaining)
      if (remaining === 0) {
        window.clearInterval(timerId)
        submitToBackend(session.assessmentId, true)
      }
    }, 1000)

    return () => window.clearInterval(timerId)
  }, [session, proctor.proctorReady, result, submitToBackend])

  // Warn user before accidental page refresh/close during active assessment
  useEffect(() => {
    if (!session || !proctor.proctorReady || result || submitting) return

    function handleBeforeUnload(e) {
      e.preventDefault()
      e.returnValue = ''
    }

    window.addEventListener('beforeunload', handleBeforeUnload)
    return () => window.removeEventListener('beforeunload', handleBeforeUnload)
  }, [session, proctor.proctorReady, result, submitting])

  async function handleSelectOption(questionId, optionId) {
    setAnswers((prev) => ({ ...prev, [questionId]: optionId }))
    if (!session?.assessmentId) return

    const token = localStorage.getItem('cc_token')
    try {
      await fetch(`/api/assessments/${session.assessmentId}/answers`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          questionId,
          selectedOptionId: optionId,
        }),
      })
    } catch {
      // Answer remains in local state and will also be sent on final submit
    }
  }

  function goToQuestion(index) {
    setCurrentIndex(index)
    const targetQ = session?.questions?.[index]
    if (targetQ) {
      setViewedIds((prev) =>
        prev.includes(targetQ.questionId) ? prev : [...prev, targetQ.questionId]
      )
    }
  }

  function handlePrevious() {
    if (currentIndex > 0) {
      goToQuestion(currentIndex - 1)
    }
  }

  function handleNext() {
    if (!session) return
    if (currentIndex + 1 < session.questions.length) {
      goToQuestion(currentIndex + 1)
    } else {
      submitToBackend(session.assessmentId, false)
    }
  }

  if (loading) {
    return (
      <div className="assessment-shell">
        <AssessmentTopbar />
        <div className="assessment-body">
          <div className="cc-card" style={{ padding: 24 }}>
            <p className="portal-subtitle">Loading assessment details...</p>
          </div>
        </div>
      </div>
    )
  }

  // Post-MCQ break & score summary screen before optional coding assessment
  if (result) {
    return (
      <div className="assessment-shell">
        <AssessmentTopbar />
        <div className="assessment-body">
          <div
            className="cc-card"
            style={{ padding: 32, maxWidth: 620, margin: '32px auto' }}
          >
            <StatusBadge tone="green">MCQ ASSESSMENT COMPLETED</StatusBadge>
            <h1 className="portal-title" style={{ marginTop: 12 }}>
              Great work! Take a short break.
            </h1>
            <p className="portal-subtitle" style={{ marginTop: 8 }}>
              Your MCQ answers have been saved and scored. You can start the
              Coding Assessment now or return to your Dashboard and take it
              later.
            </p>

            <div
              className="cc-card--soft"
              style={{
                marginTop: 20,
                padding: 18,
                display: 'grid',
                gridTemplateColumns: 'repeat(3, 1fr)',
                gap: 12,
              }}
            >
              <div>
                <div style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                  MCQ Score
                </div>
                <div style={{ fontSize: 22, fontWeight: 700 }}>
                  {result.mcqScore}%
                </div>
              </div>
              <div>
                <div style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                  Correct
                </div>
                <div style={{ fontSize: 22, fontWeight: 700 }}>
                  {result.correctCount}/{result.totalQuestions}
                </div>
              </div>
              <div>
                <div style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                  Strikes
                </div>
                <div style={{ fontSize: 22, fontWeight: 700 }}>
                  {result.strikeCount}/3
                </div>
              </div>
            </div>

            {result.breakdown?.length > 0 && (
              <div style={{ marginTop: 20 }}>
                <h2
                  style={{
                    fontSize: 14,
                    fontWeight: 600,
                    color: 'var(--cc-text)',
                    marginBottom: 10,
                  }}
                >
                  Topic / Technology Breakdown
                </h2>
                <div
                  style={{ display: 'flex', flexDirection: 'column', gap: 8 }}
                >
                  {result.breakdown.map((item) => (
                    <div
                      key={item.technologyName}
                      className="cc-card--soft"
                      style={{
                        padding: '10px 14px',
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        fontSize: 14,
                      }}
                    >
                      <span style={{ fontWeight: 500 }}>
                        {item.technologyName}
                      </span>
                      <span style={{ color: 'var(--cc-muted)' }}>
                        {item.correctCount}/{item.totalCount} ({item.percentage}
                        %)
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            )}

            <div style={{ display: 'flex', gap: 12, marginTop: 24 }}>
              <button
                type="button"
                className="cc-btn cc-btn--outline"
                onClick={() => navigate('/')}
              >
                Back to Dashboard
              </button>
              <button
                type="button"
                className="cc-btn cc-btn--navy"
                onClick={() =>
                  navigate('/assessment/coding', {
                    state: { assessmentResult: result },
                  })
                }
              >
                Start Coding Assessment
              </button>
            </div>
          </div>
        </div>
      </div>
    )
  }

  // Step 1: Assessment overview page (no screen share prompt until user clicks Start)
  if (!wantsToStart && !session) {
    return (
      <div className="assessment-shell">
        <AssessmentTopbar />
        <div className="assessment-body">
          <div
            className="cc-card"
            style={{ padding: 32, maxWidth: 640, margin: '32px auto' }}
          >
            <StatusBadge tone="blue">BASELINE ASSESSMENT</StatusBadge>
            <h1 className="portal-title" style={{ marginTop: 12 }}>
              Baseline MCQ Assessment{careerName ? ` (${careerName})` : ''}
            </h1>
            <p className="portal-subtitle" style={{ marginTop: 8 }}>
              Review the assessment details below. Your {mcqDurationMinutes}
              -minute timer will only start after you proceed and enable
              proctoring.
            </p>
            <ul
              style={{
                marginTop: 14,
                paddingLeft: 20,
                color: 'var(--cc-text)',
                fontSize: 14,
                lineHeight: '24px',
              }}
            >
              <li>
                <strong>Format:</strong> Up to 20 multiple-choice questions
                tailored to your selected technologies.
              </li>
              <li>
                <strong>Duration:</strong> {mcqDurationMinutes} minutes with
                automatic answer saving.
              </li>
              <li>
                <strong>Proctoring:</strong> Entire-screen share and fullscreen
                mode will be requested on the next step.
              </li>
            </ul>

            {error && (
              <p className="error" role="alert" style={{ marginTop: 14 }}>
                {error}
              </p>
            )}

            <div style={{ display: 'flex', gap: 12, marginTop: 22 }}>
              <button
                type="button"
                className="cc-btn cc-btn--outline"
                onClick={() => navigate('/')}
              >
                Back to Dashboard
              </button>
              <button
                type="button"
                className="cc-btn cc-btn--navy"
                onClick={() => setWantsToStart(true)}
              >
                {hasInProgress
                  ? 'Resume MCQ Assessment'
                  : 'Start MCQ Assessment'}
              </button>
            </div>
          </div>
        </div>
      </div>
    )
  }

  // Step 2: Proctoring setup gate (only shown after clicking Start MCQ Assessment)
  if (!session || !proctor.proctorReady) {
    return (
      <div className="assessment-shell">
        <AssessmentTopbar />
        <div className="assessment-body">
          <div
            className="cc-card"
            style={{ padding: 32, maxWidth: 640, margin: '32px auto' }}
          >
            <StatusBadge tone="blue">PROCTORED ASSESSMENT</StatusBadge>
            <h1 className="portal-title" style={{ marginTop: 12 }}>
              Baseline MCQ Assessment{careerName ? ` (${careerName})` : ''}
            </h1>
            <p className="portal-subtitle" style={{ marginTop: 8 }}>
              Your {mcqDurationMinutes}-minute timer will only begin after you
              click Start below. To prevent switching tabs or glancing at other
              apps, this assessment requires:
            </p>
            <ul
              style={{
                marginTop: 14,
                paddingLeft: 20,
                color: 'var(--cc-text)',
                fontSize: 14,
                lineHeight: '24px',
              }}
            >
              <li>
                <strong>Entire Screen Share:</strong> Select{' '}
                <em>Entire Screen</em> when prompted (snapshots are logged if a
                violation occurs).
              </li>
              <li>
                <strong>Fullscreen Mode:</strong> Browser tabs and taskbar stay
                hidden.
              </li>
              <li>
                <strong>10s Grace &amp; 3-Strike Limit:</strong> Leaving
                fullscreen or switching tabs opens a 10-second red warning; not
                returning in time or hitting 3 strikes auto-submits.
              </li>
            </ul>

            {(error || proctor.proctorError) && (
              <p className="error" role="alert" style={{ marginTop: 14 }}>
                {error || proctor.proctorError}
              </p>
            )}

            <div style={{ display: 'flex', gap: 12, marginTop: 22 }}>
              <button
                type="button"
                className="cc-btn cc-btn--outline"
                onClick={() => navigate('/')}
              >
                Back to Dashboard
              </button>
              <button
                type="button"
                className="cc-btn cc-btn--navy"
                disabled={starting}
                onClick={handleStartClick}
              >
                {starting
                  ? 'Starting...'
                  : hasInProgress
                    ? 'Resume Assessment in Fullscreen'
                    : 'Share Entire Screen & Start Assessment'}
              </button>
            </div>
          </div>
        </div>
      </div>
    )
  }

  if (session.questions.length === 0) {
    return (
      <div className="assessment-shell">
        <AssessmentTopbar />
        <div className="assessment-body">
          <div className="cc-card" style={{ padding: 24 }}>
            <p className="error" role="alert">
              No questions available for your selected career.
            </p>
            <button
              type="button"
              className="cc-btn cc-btn--navy"
              style={{ marginTop: 16 }}
              onClick={() => navigate('/career-selection')}
            >
              Back to Career Selection
            </button>
          </div>
        </div>
      </div>
    )
  }

  const questions = session.questions
  const totalQuestions = questions.length
  const questionNumber = currentIndex + 1
  const currentQuestion = questions[currentIndex]
  const answeredCount = questions.filter((q) =>
    Boolean(answers[q.questionId])
  ).length

  return (
    <div className="assessment-shell">
      <AssessmentTopbar />

      {proctor.lockedReason && (
        <div
          role="dialog"
          aria-modal="true"
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 1000,
            background: 'rgba(127, 29, 29, 0.96)',
            backdropFilter: 'blur(8px)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 24,
          }}
        >
          <div
            className="cc-card"
            style={{
              padding: 36,
              maxWidth: 500,
              textAlign: 'center',
              borderColor: '#ef4444',
              background: 'var(--cc-red-bg)',
            }}
          >
            <StatusBadge tone="red">
              PROCTORING VIOLATION ({proctor.strikeCount}/{proctor.maxStrikes})
            </StatusBadge>
            <h2
              className="cc-section-title"
              style={{ marginTop: 14, color: 'var(--cc-red-text)' }}
            >
              Return to Fullscreen Immediately
            </h2>
            <p
              style={{
                marginTop: 10,
                fontSize: 44,
                fontWeight: 700,
                lineHeight: 1.1,
                color: '#ef4444',
              }}
            >
              {proctor.graceSecondsLeft}s
            </p>
            <p
              className="portal-subtitle"
              style={{ marginTop: 10, color: 'var(--cc-red-text)' }}
            >
              {proctor.lockedReason} Your assessment will auto-submit when the
              countdown reaches 0.
            </p>
            {proctor.proctorError && (
              <p className="error" role="alert" style={{ marginTop: 10 }}>
                {proctor.proctorError}
              </p>
            )}
            <button
              type="button"
              className="cc-btn cc-btn--navy"
              style={{ marginTop: 22 }}
              onClick={proctor.startProctoring}
            >
              Return to Fullscreen &amp; Resume
            </button>
          </div>
        </div>
      )}

      <div className="assessment-body">
        {proctor.warningMessage && (
          <div
            className="cc-card"
            role="alert"
            style={{
              padding: '12px 16px',
              borderColor: '#f59e0b',
              background: 'var(--cc-amber-bg)',
              color: 'var(--cc-amber-text)',
              fontSize: 14,
              fontWeight: 500,
            }}
          >
            {proctor.warningMessage}
          </div>
        )}

        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 16,
          }}
        >
          <div>
            <h1 className="portal-title">
              Baseline MCQ Assessment ({session.careerName})
            </h1>
            <p className="portal-subtitle portal-subtitle--lg">
              Answer the questions below to evaluate your current skill level.
              Strikes: {proctor.strikeCount}/{proctor.maxStrikes}
            </p>
          </div>

          <div
            className="cc-card--soft"
            style={{
              width: 192,
              padding: '12px 20px',
              display: 'flex',
              flexDirection: 'column',
            }}
          >
            <span
              style={{
                fontSize: 12,
                fontWeight: 500,
                color: 'var(--cc-muted)',
              }}
            >
              Time remaining
            </span>
            <span
              style={{
                fontSize: 26,
                fontWeight: 600,
                lineHeight: '39px',
                color: 'var(--cc-text)',
              }}
            >
              {formatCountdown(timeLeftMs)}
            </span>
          </div>
        </div>

        <div className="mcq-layout">
          <section className="mcq-card">
            <div className="mcq-card-top">
              <span
                style={{
                  fontSize: 14,
                  fontWeight: 600,
                  color: 'var(--cc-blue)',
                }}
              >
                Question {questionNumber} of {totalQuestions}
              </span>
              <StatusBadge tone="blue">
                {currentQuestion.technologyName} · {currentQuestion.topicName}
              </StatusBadge>
            </div>

            <h2 className="mcq-question-text">
              {currentQuestion.questionText}
            </h2>
            <p className="mcq-helper">Select one answer.</p>

            <div className="mcq-options">
              {currentQuestion.options.map((opt) => {
                const isSelected =
                  answers[currentQuestion.questionId] === opt.id
                return (
                  <button
                    key={opt.id}
                    type="button"
                    className={`mcq-option${isSelected ? ' selected' : ''}`}
                    onClick={() =>
                      handleSelectOption(currentQuestion.questionId, opt.id)
                    }
                  >
                    <span className="mcq-radio" />
                    <span>
                      <strong>{opt.id}.</strong> {opt.text}
                    </span>
                  </button>
                )
              })}
            </div>

            <div className="mcq-actions">
              <button
                type="button"
                disabled={currentIndex === 0}
                onClick={handlePrevious}
                className={`cc-btn cc-btn--lg ${
                  currentIndex === 0 ? 'cc-btn--disabled' : 'cc-btn--outline'
                }`}
                style={{ width: 116 }}
              >
                Previous
              </button>

              <button
                type="button"
                disabled={submitting}
                onClick={handleNext}
                className="cc-btn cc-btn--navy cc-btn--lg"
                style={{ width: 116 }}
              >
                {submitting
                  ? 'Saving...'
                  : questionNumber < totalQuestions
                    ? 'Next'
                    : 'Finish'}
              </button>
            </div>
          </section>

          <aside className="mcq-nav-card">
            <h2
              style={{
                fontSize: 18,
                fontWeight: 600,
                lineHeight: '27px',
                color: 'var(--cc-text)',
              }}
            >
              Question Navigation
            </h2>
            <p style={{ marginTop: 6, fontSize: 13, color: 'var(--cc-muted)' }}>
              {answeredCount} of {totalQuestions} answered
            </p>

            <div className="mcq-nav-grid">
              {questions.map((q, index) => {
                const num = index + 1
                const isCurrent = num === questionNumber
                const isAnswered = Boolean(answers[q.questionId])
                const isViewed = viewedIds.includes(q.questionId)

                let buttonClass = 'mcq-nav-num'
                if (isCurrent) buttonClass += ' current'
                else if (isAnswered) buttonClass += ' answered'
                else if (isViewed) buttonClass += ' viewed'

                return (
                  <button
                    key={q.questionId}
                    type="button"
                    className={buttonClass}
                    onClick={() => goToQuestion(index)}
                  >
                    {num}
                  </button>
                )
              })}
            </div>

            <div className="mcq-legend">
              <div className="mcq-legend-item">
                <span
                  className="mcq-swatch"
                  style={{ background: 'var(--cc-blue)' }}
                />
                <span>Current</span>
              </div>
              <div className="mcq-legend-item">
                <span
                  className="mcq-swatch"
                  style={{ background: 'var(--cc-green-accent)' }}
                />
                <span>Answered</span>
              </div>
              <div className="mcq-legend-item">
                <span
                  className="mcq-swatch"
                  style={{ background: '#f59e0b' }}
                />
                <span>Viewed</span>
              </div>
              <div className="mcq-legend-item">
                <span
                  className="mcq-swatch"
                  style={{ background: '#cbd2de' }}
                />
                <span>Unanswered</span>
              </div>
            </div>

            <button
              type="button"
              disabled={submitting}
              onClick={() => submitToBackend(session.assessmentId, false)}
              className="cc-btn cc-btn--navy cc-btn--lg cc-btn--full"
            >
              {submitting ? 'Submitting...' : 'Submit Assessment'}
            </button>
          </aside>
        </div>

        <footer
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            fontSize: 13,
            color: 'var(--cc-muted)',
          }}
        >
          <span>
            Choose one answer per question. You can review your answers before
            submitting.
          </span>
          <span style={{ fontWeight: 500 }}>
            {totalQuestions} questions • {session.durationMinutes} minutes
          </span>
        </footer>
      </div>
    </div>
  )
}
