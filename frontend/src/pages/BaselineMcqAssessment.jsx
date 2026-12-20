import { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import AssessmentTopbar from '../components/AssessmentTopbar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

function formatCountdown(msRemaining) {
  const totalSeconds = Math.max(0, Math.floor(msRemaining / 1000))
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
}

export default function BaselineMcqAssessment() {
  const navigate = useNavigate()
  const [session, setSession] = useState(null)
  const [currentIndex, setCurrentIndex] = useState(0)
  const [answers, setAnswers] = useState({})
  const [strikeCount, setStrikeCount] = useState(0)
  const [proctorWarning, setProctorWarning] = useState('')
  const [timeLeftMs, setTimeLeftMs] = useState(45 * 60 * 1000)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  const submittingRef = useRef(false)
  const answersRef = useRef({})

  useEffect(() => {
    answersRef.current = answers
  }, [answers])

  const submitToBackend = useCallback(
    async (assessmentId, timedOut = false) => {
      if (submittingRef.current) return
      submittingRef.current = true
      setSubmitting(true)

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
        const result = await res.json().catch(() => ({}))
        if (!res.ok) {
          setError(result.message || 'Unable to submit assessment')
          submittingRef.current = false
          setSubmitting(false)
          return
        }
        navigate('/assessment/coding', {
          state: { assessmentResult: result },
        })
      } catch {
        setError('Unable to reach server while submitting.')
        submittingRef.current = false
        setSubmitting(false)
      }
    },
    [navigate]
  )

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    let cancelled = false
    async function startAssessment() {
      try {
        const res = await fetch('/api/assessments/start', {
          method: 'POST',
          headers: { Authorization: `Bearer ${token}` },
        })
        if (res.status === 401) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          localStorage.removeItem('cc_onboarding_complete')
          navigate('/login', { replace: true })
          return
        }
        const data = await res.json().catch(() => ({}))
        if (!res.ok) {
          if (!cancelled) {
            setError(data.message || 'Unable to start assessment')
          }
          return
        }
        if (!cancelled) {
          setSession(data)
          setAnswers(data.savedAnswers || {})
          setStrikeCount(data.strikeCount || 0)
          if (data.expiresAt) {
            setTimeLeftMs(
              Math.max(0, new Date(data.expiresAt).getTime() - Date.now())
            )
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

    startAssessment()
    return () => {
      cancelled = true
    }
  }, [navigate])

  useEffect(() => {
    if (!session?.expiresAt) return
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
  }, [session, submitToBackend])

  useEffect(() => {
    if (!session?.assessmentId) return

    async function reportViolation(violationType) {
      if (submittingRef.current) return
      const token = localStorage.getItem('cc_token')
      if (!token) return
      try {
        const res = await fetch(
          `/api/assessments/${session.assessmentId}/violations`,
          {
            method: 'POST',
            headers: {
              'Content-Type': 'application/json',
              Authorization: `Bearer ${token}`,
            },
            body: JSON.stringify({ violationType }),
          }
        )
        if (!res.ok) return
        const payload = await res.json()
        setStrikeCount(payload.strikeCount)
        if (payload.autoSubmitted) {
          setProctorWarning(
            `Maximum strikes (${payload.maxStrikes}) reached. Assessment auto-submitted.`
          )
          navigate('/', { replace: true })
        } else {
          setProctorWarning(
            `Proctoring warning (${payload.strikeCount}/${payload.maxStrikes}): stay on this tab during the assessment.`
          )
        }
      } catch {
        // Ignore transient network errors during proctor logging
      }
    }

    function handleVisibilityChange() {
      if (document.hidden) {
        reportViolation('TAB_BLUR')
      }
    }

    function handleFullscreenChange() {
      if (!document.fullscreenElement && session.questions?.length > 0) {
        reportViolation('FULLSCREEN_EXIT')
      }
    }

    document.addEventListener('visibilitychange', handleVisibilityChange)
    document.addEventListener('fullscreenchange', handleFullscreenChange)
    return () => {
      document.removeEventListener('visibilitychange', handleVisibilityChange)
      document.removeEventListener('fullscreenchange', handleFullscreenChange)
    }
  }, [session, navigate])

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

  function handlePrevious() {
    if (currentIndex > 0) {
      setCurrentIndex(currentIndex - 1)
    }
  }

  function handleNext() {
    if (!session) return
    if (currentIndex + 1 < session.questions.length) {
      setCurrentIndex(currentIndex + 1)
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
            <p className="portal-subtitle">
              Preparing your personalized assessment...
            </p>
          </div>
        </div>
      </div>
    )
  }

  if (error || !session || session.questions.length === 0) {
    return (
      <div className="assessment-shell">
        <AssessmentTopbar />
        <div className="assessment-body">
          <div className="cc-card" style={{ padding: 24 }}>
            <p className="error" role="alert">
              {error || 'No questions available for your selected career.'}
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

      <div className="assessment-body">
        {proctorWarning && (
          <div
            className="cc-card"
            role="alert"
            style={{
              padding: '12px 16px',
              borderColor: '#f59e0b',
              background: '#fffbeb',
              color: '#92400e',
              fontSize: 14,
              fontWeight: 500,
            }}
          >
            {proctorWarning}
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
              Strikes: {strikeCount}/{session.maxStrikes}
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

                let buttonClass = 'mcq-nav-num'
                if (isCurrent) buttonClass += ' current'
                else if (isAnswered) buttonClass += ' answered'

                return (
                  <button
                    key={q.questionId}
                    type="button"
                    className={buttonClass}
                    onClick={() => setCurrentIndex(index)}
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
