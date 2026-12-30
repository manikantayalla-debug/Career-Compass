import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Editor from '@monaco-editor/react'
import AssessmentTopbar from '../components/AssessmentTopbar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'
import useProctoring from '../hooks/useProctoring.js'

const LANGUAGES = [
  { label: 'Python 3', value: 'python' },
  { label: 'JavaScript', value: 'javascript' },
  { label: 'Java 15', value: 'java' },
]

const CODING_DURATION_MS = 30 * 60 * 1000

function formatCountdown(msRemaining) {
  const totalSeconds = Math.max(0, Math.floor(msRemaining / 1000))
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
}

export default function CodingAssessment() {
  const navigate = useNavigate()
  const [wantsToStart, setWantsToStart] = useState(false)
  const [starting, setStarting] = useState(false)
  const [codingStatus, setCodingStatus] = useState(null)
  const [statusLoading, setStatusLoading] = useState(true)
  const [session, setSession] = useState(null)
  const [activeProblemIdx, setActiveProblemIdx] = useState(0)
  const [language, setLanguage] = useState('python')
  const [codeByProblemLang, setCodeByProblemLang] = useState({})
  const [running, setRunning] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [executionResult, setExecutionResult] = useState(null)
  const [submittedByProblem, setSubmittedByProblem] = useState({})
  const [consoleTab, setConsoleTab] = useState('cases')
  const [activeCaseIdx, setActiveCaseIdx] = useState(0)
  const [timeLeftMs, setTimeLeftMs] = useState(CODING_DURATION_MS)
  const [showExitConfirm, setShowExitConfirm] = useState(false)
  const [finished, setFinished] = useState(false)
  const [error, setError] = useState('')

  const handleAutoSubmitRedirect = useCallback(() => {
    navigate('/', { replace: true })
  }, [navigate])

  const proctor = useProctoring({
    assessmentId: session?.assessmentId,
    enabled: Boolean(session && !finished),
    initialStrikes: session?.strikeCount || 0,
    maxStrikes: session?.maxStrikes || 3,
    onAutoSubmit: handleAutoSubmitRedirect,
  })

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }
    let cancelled = false
    fetch('/api/coding/status', {
      headers: { Authorization: `Bearer ${token}` },
    })
      .then(async (res) => {
        if (res.status === 401) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          localStorage.removeItem('cc_onboarding_complete')
          navigate('/login', { replace: true })
          return null
        }
        return res.ok ? res.json() : null
      })
      .then((data) => {
        if (!cancelled && data) setCodingStatus(data)
      })
      .catch(() => {})
      .finally(() => {
        if (!cancelled) setStatusLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [navigate])

  useEffect(() => {
    if (!session || !proctor.proctorReady || finished) return

    function handleBeforeUnload(e) {
      e.preventDefault()
      e.returnValue = ''
    }

    window.addEventListener('beforeunload', handleBeforeUnload)
    return () => window.removeEventListener('beforeunload', handleBeforeUnload)
  }, [session, proctor.proctorReady, finished])

  async function handleStartProctoredCoding() {
    setError('')
    setStarting(true)
    try {
      await proctor.startProctoring()
      if (!document.fullscreenElement) {
        return
      }

      const token = localStorage.getItem('cc_token')
      const res = await fetch('/api/coding/start', {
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
        setError(data.message || 'Unable to start coding assessment')
        return
      }
      setSession(data)
      setTimeLeftMs((data.durationMinutes || 30) * 60 * 1000)
    } catch {
      setError('Unable to reach server. Please try again.')
    } finally {
      setStarting(false)
    }
  }

  const currentProblem = session?.problems?.[activeProblemIdx] || null
  const codeKey = currentProblem ? `${currentProblem.codingId}:${language}` : ''
  const starterForLang = currentProblem?.starterCode?.[language] ?? ''
  const currentCode = currentProblem
    ? (codeByProblemLang[codeKey] ?? starterForLang)
    : ''

  function handleCodeChange(nextCode) {
    if (!codeKey) return
    setCodeByProblemLang((prev) => ({
      ...prev,
      [codeKey]: nextCode ?? '',
    }))
  }

  function handleResetCode() {
    if (!codeKey) return
    setCodeByProblemLang((prev) => ({
      ...prev,
      [codeKey]: starterForLang,
    }))
    setExecutionResult(null)
    setConsoleTab('cases')
    setActiveCaseIdx(0)
    setError('')
  }

  async function executeEndpoint(endpoint) {
    if (!session || !currentProblem) return
    const token = localStorage.getItem('cc_token')
    setError('')
    try {
      const res = await fetch(
        `/api/coding/${session.assessmentId}/${endpoint}`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({
            codingId: currentProblem.codingId,
            language,
            code: currentCode,
          }),
        }
      )
      const data = await res.json().catch(() => ({}))
      if (!res.ok) {
        setError(data.message || 'Code execution failed')
        setConsoleTab('result')
        return null
      }
      setExecutionResult(data)
      setConsoleTab('result')
      setActiveCaseIdx(0)
      return data
    } catch {
      setError('Unable to reach server during code execution.')
      setConsoleTab('result')
      return null
    }
  }

  async function handleRunCode() {
    setRunning(true)
    await executeEndpoint('run')
    setRunning(false)
  }

  async function handleSubmitProblem() {
    setSubmitting(true)
    const data = await executeEndpoint('submit')
    if (data && currentProblem) {
      setSubmittedByProblem((prev) => ({
        ...prev,
        [currentProblem.codingId]:
          prev[currentProblem.codingId] === 'ACCEPTED' ||
          data.executionStatus === 'ACCEPTED'
            ? 'ACCEPTED'
            : 'ATTEMPTED',
      }))
    }
    setSubmitting(false)
  }

  const handleFinishCoding = useCallback(async () => {
    proctor.stopProctoring()
    setFinished(true)
    if (session?.assessmentId) {
      const token = localStorage.getItem('cc_token')
      await fetch(`/api/coding/${session.assessmentId}/finish`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
      }).catch(() => {})
    }
    navigate('/')
  }, [proctor, session, navigate])

  useEffect(() => {
    if (!session || !proctor.proctorReady || finished) return
    const durationMs = (session.durationMinutes || 30) * 60 * 1000
    const targetTime = Date.now() + durationMs
    const timerId = window.setInterval(() => {
      const remaining = Math.max(0, targetTime - Date.now())
      setTimeLeftMs(remaining)
      if (remaining === 0) {
        window.clearInterval(timerId)
        handleFinishCoding()
      }
    }, 1000)

    return () => window.clearInterval(timerId)
  }, [session, proctor.proctorReady, finished, handleFinishCoding])

  if (finished) {
    return null
  }

  if (!wantsToStart && !session) {
    if (statusLoading) {
      return (
        <div className="assessment-shell">
          <AssessmentTopbar />
          <div className="assessment-body">
            <div
              className="cc-card"
              style={{ padding: 32, maxWidth: 640, margin: '32px auto' }}
            >
              <p className="portal-subtitle">
                Checking coding assessment status...
              </p>
            </div>
          </div>
        </div>
      )
    }

    if (codingStatus?.codingCompleted) {
      return (
        <div className="assessment-shell">
          <AssessmentTopbar />
          <div className="assessment-body">
            <div
              className="cc-card"
              style={{ padding: 32, maxWidth: 640, margin: '32px auto' }}
            >
              <StatusBadge tone="green">COMPLETED</StatusBadge>
              <h1 className="portal-title" style={{ marginTop: 12 }}>
                Coding Assessment Already Submitted
              </h1>
              <p className="portal-subtitle" style={{ marginTop: 8 }}>
                You have already completed the coding section for your latest
                assessment (Coding Score:{' '}
                <strong>
                  {Math.round(Number(codingStatus.codingScore ?? 0))}%
                </strong>
                ).
              </p>
              <div
                style={{
                  marginTop: 20,
                  display: 'flex',
                  gap: 12,
                  flexWrap: 'wrap',
                }}
              >
                <button
                  type="button"
                  className="cc-btn cc-btn--navy"
                  onClick={() => navigate('/skill-gap')}
                >
                  View Skill Gap Analysis
                </button>
                <button
                  type="button"
                  className="cc-btn cc-btn--outline"
                  onClick={() => navigate('/')}
                >
                  Back to Dashboard
                </button>
              </div>
            </div>
          </div>
        </div>
      )
    }

    if (codingStatus && !codingStatus.mcqCompleted) {
      return (
        <div className="assessment-shell">
          <AssessmentTopbar />
          <div className="assessment-body">
            <div
              className="cc-card"
              style={{ padding: 32, maxWidth: 640, margin: '32px auto' }}
            >
              <StatusBadge tone="grey">LOCKED</StatusBadge>
              <h1 className="portal-title" style={{ marginTop: 12 }}>
                Complete MCQ Section First
              </h1>
              <p className="portal-subtitle" style={{ marginTop: 8 }}>
                Please finish your MCQ assessment before starting the Coding
                section.
              </p>
              <div style={{ marginTop: 20 }}>
                <button
                  type="button"
                  className="cc-btn cc-btn--navy"
                  onClick={() => navigate('/assessment/mcq')}
                >
                  Go to MCQ Assessment
                </button>
              </div>
            </div>
          </div>
        </div>
      )
    }

    return (
      <div className="assessment-shell">
        <AssessmentTopbar />
        <div className="assessment-body">
          <div
            className="cc-card"
            style={{ padding: 32, maxWidth: 640, margin: '32px auto' }}
          >
            <StatusBadge tone="blue">CODING ASSESSMENT</StatusBadge>
            <h1 className="portal-title" style={{ marginTop: 12 }}>
              Baseline Coding Assessment
            </h1>
            <p className="portal-subtitle" style={{ marginTop: 8 }}>
              Complete the starter function in Python, JavaScript, or Java. No
              input/output boilerplate needed—your function is tested
              automatically.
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
                <strong>Run Code:</strong> Test against visible sample cases
                inside the Monaco Editor.
              </li>
              <li>
                <strong>Submit Code:</strong> Evaluates all sample and hidden
                test cases and updates your score.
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
                Start Coding Assessment
              </button>
            </div>
          </div>
        </div>
      </div>
    )
  }

  if (!session || !proctor.proctorReady) {
    return (
      <div className="assessment-shell">
        <AssessmentTopbar />
        <div className="assessment-body">
          <div
            className="cc-card"
            style={{ padding: 32, maxWidth: 640, margin: '32px auto' }}
          >
            <StatusBadge tone="blue">PROCTORED CODING</StatusBadge>
            <h1 className="portal-title" style={{ marginTop: 12 }}>
              Enable Screen Share &amp; Fullscreen
            </h1>
            <p className="portal-subtitle" style={{ marginTop: 8 }}>
              Share your <strong>Entire Screen</strong> and enter fullscreen to
              open the coding environment. Leaving fullscreen gives a 10-second
              red warning before auto-submit.
            </p>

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
                onClick={handleStartProctoredCoding}
              >
                {starting
                  ? 'Starting...'
                  : 'Share Entire Screen & Open Code Editor'}
              </button>
            </div>
          </div>
        </div>
      </div>
    )
  }

  if (!currentProblem) {
    return (
      <div className="assessment-shell">
        <AssessmentTopbar />
        <div className="assessment-body">
          <div className="cc-card" style={{ padding: 24 }}>
            <p className="error" role="alert">
              No coding problems available yet.
            </p>
            <button
              type="button"
              className="cc-btn cc-btn--navy"
              style={{ marginTop: 16 }}
              onClick={handleFinishCoding}
            >
              Back to Dashboard
            </button>
          </div>
        </div>
      </div>
    )
  }

  const samples = currentProblem.sampleTestCases || []
  const resultCases = executionResult?.results || []
  const activeSample = samples[activeCaseIdx] || samples[0]
  const activeResult = resultCases[activeCaseIdx] || resultCases[0]
  const difficultyColor =
    currentProblem.difficulty === 'EASY'
      ? '#4ade80'
      : currentProblem.difficulty === 'HARD'
        ? '#f87171'
        : '#fbbf24'

  return (
    <div
      style={{
        height: '100vh',
        display: 'flex',
        flexDirection: 'column',
        background: '#0b1120',
        color: '#e2e8f0',
        overflow: 'hidden',
      }}
    >
      {showExitConfirm && (
        <div
          role="dialog"
          aria-modal="true"
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 999,
            background: 'rgba(15, 23, 42, 0.8)',
            backdropFilter: 'blur(4px)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 24,
          }}
        >
          <div
            className="cc-card"
            style={{ padding: 28, maxWidth: 440, textAlign: 'center' }}
          >
            <h2 className="cc-section-title">Finish Coding Assessment?</h2>
            <p className="portal-subtitle" style={{ marginTop: 8 }}>
              Make sure you clicked <strong>Submit</strong> on all problems you
              solved before exiting.
            </p>
            <div
              style={{
                display: 'flex',
                justifyContent: 'center',
                gap: 12,
                marginTop: 22,
              }}
            >
              <button
                type="button"
                className="cc-btn cc-btn--outline"
                onClick={() => setShowExitConfirm(false)}
              >
                Cancel
              </button>
              <button
                type="button"
                className="cc-btn cc-btn--navy"
                onClick={handleFinishCoding}
              >
                Confirm &amp; Exit
              </button>
            </div>
          </div>
        </div>
      )}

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

      {/* Compact single-row LeetCode-style top bar */}
      <header
        style={{
          height: 52,
          padding: '0 16px',
          background: '#111827',
          borderBottom: '1px solid #1f2937',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 12,
          flexShrink: 0,
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <span
            style={{
              fontWeight: 700,
              fontSize: 15,
              color: '#f8fafc',
              marginRight: 6,
            }}
          >
            Career Compass
          </span>
          {session.problems.map((p, idx) => {
            const active = idx === activeProblemIdx
            const submitState = submittedByProblem[p.codingId]
            const isAccepted = submitState === 'ACCEPTED'
            const isAttempted = submitState === 'ATTEMPTED'
            return (
              <button
                key={p.codingId}
                type="button"
                onClick={() => {
                  setActiveProblemIdx(idx)
                  setExecutionResult(null)
                  setConsoleTab('cases')
                  setActiveCaseIdx(0)
                  setError('')
                }}
                style={{
                  padding: '6px 12px',
                  borderRadius: 6,
                  border: active
                    ? '1px solid #3b82f6'
                    : isAccepted
                      ? '1px solid #22c55e'
                      : isAttempted
                        ? '1px solid #f59e0b'
                        : '1px solid #374151',
                  background: isAccepted
                    ? active
                      ? '#166534'
                      : '#14532d'
                    : active
                      ? '#1e3a8a'
                      : '#1f2937',
                  color: isAccepted ? '#dcfce7' : '#f8fafc',
                  fontSize: 13,
                  fontWeight: 600,
                  cursor: 'pointer',
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: 6,
                }}
              >
                {isAccepted && <span>✓</span>}
                {isAttempted && !isAccepted && (
                  <span style={{ color: '#fbbf24' }}>●</span>
                )}
                <span>
                  {idx + 1}. {p.title}
                </span>
              </button>
            )
          })}
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <span
            style={{
              padding: '4px 10px',
              borderRadius: 999,
              fontSize: 12,
              fontWeight: 600,
              background: '#1f2937',
              color: timeLeftMs < 5 * 60 * 1000 ? '#fca5a5' : '#e2e8f0',
            }}
          >
            Time: {formatCountdown(timeLeftMs)}
          </span>
          <span
            style={{
              padding: '4px 10px',
              borderRadius: 999,
              fontSize: 12,
              fontWeight: 600,
              background: proctor.strikeCount > 0 ? '#78350f' : '#1f2937',
              color: proctor.strikeCount > 0 ? '#fde68a' : '#94a3b8',
            }}
          >
            Strikes: {proctor.strikeCount}/{proctor.maxStrikes}
          </span>
          <button
            type="button"
            disabled={running || submitting}
            onClick={handleRunCode}
            style={{
              padding: '7px 14px',
              borderRadius: 6,
              border: '1px solid #374151',
              background: '#1f2937',
              color: '#f8fafc',
              fontSize: 13,
              fontWeight: 600,
              cursor: 'pointer',
            }}
          >
            {running ? 'Running...' : 'Run'}
          </button>
          <button
            type="button"
            disabled={running || submitting}
            onClick={handleSubmitProblem}
            style={{
              padding: '7px 16px',
              borderRadius: 6,
              border: 'none',
              background: '#16a34a',
              color: '#ffffff',
              fontSize: 13,
              fontWeight: 600,
              cursor: 'pointer',
            }}
          >
            {submitting ? 'Submitting...' : 'Submit'}
          </button>
          <button
            type="button"
            onClick={() => setShowExitConfirm(true)}
            style={{
              padding: '7px 14px',
              borderRadius: 6,
              border: 'none',
              background: '#2563eb',
              color: '#ffffff',
              fontSize: 13,
              fontWeight: 600,
              cursor: 'pointer',
            }}
          >
            Finish
          </button>
        </div>
      </header>

      {proctor.warningMessage && (
        <div
          role="alert"
          style={{
            padding: '8px 16px',
            background: '#78350f',
            color: '#fef3c7',
            fontSize: 13,
            fontWeight: 500,
            borderBottom: '1px solid #92400e',
          }}
        >
          {proctor.warningMessage}
        </div>
      )}

      {/* Full-height 2-column IDE split */}
      <div
        style={{
          flex: 1,
          minHeight: 0,
          display: 'grid',
          gridTemplateColumns: '42% 58%',
          gap: 8,
          padding: 8,
        }}
      >
        {/* Left Pane: Problem Description */}
        <section
          style={{
            background: '#111827',
            border: '1px solid #1f2937',
            borderRadius: 8,
            padding: 24,
            overflowY: 'auto',
            display: 'flex',
            flexDirection: 'column',
            gap: 18,
          }}
        >
          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
            }}
          >
            <span style={{ fontSize: 12, color: '#94a3b8', fontWeight: 600 }}>
              {currentProblem.technologyName} · {currentProblem.topicName}
            </span>
            <span
              style={{
                fontSize: 12,
                fontWeight: 700,
                color: difficultyColor,
                background: '#1f2937',
                padding: '3px 10px',
                borderRadius: 999,
              }}
            >
              {currentProblem.difficulty} · {currentProblem.points} pts
            </span>
          </div>

          <h1 style={{ fontSize: 22, fontWeight: 700, color: '#f8fafc' }}>
            {activeProblemIdx + 1}. {currentProblem.title}
          </h1>

          <p style={{ fontSize: 14, lineHeight: '22px', color: '#cbd5e1' }}>
            {currentProblem.problemStatement}
          </p>

          <div
            style={{
              background: '#0f172a',
              border: '1px solid #1e293b',
              borderRadius: 6,
              padding: 14,
              fontSize: 13,
              lineHeight: '22px',
              color: '#cbd5e1',
            }}
          >
            <div>
              <strong style={{ color: '#f8fafc' }}>Input:</strong>{' '}
              {currentProblem.inputFormat}
            </div>
            <div>
              <strong style={{ color: '#f8fafc' }}>Returns:</strong>{' '}
              {currentProblem.outputFormat}
            </div>
            {currentProblem.constraints && (
              <div>
                <strong style={{ color: '#f8fafc' }}>Constraints:</strong>{' '}
                <code style={{ color: '#93c5fd' }}>
                  {currentProblem.constraints}
                </code>
              </div>
            )}
          </div>

          {samples.length > 0 && (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              {samples.map((tc, idx) => (
                <div
                  key={tc.testCaseId}
                  style={{
                    background: '#0f172a',
                    border: '1px solid #1e293b',
                    borderRadius: 6,
                    padding: 14,
                    fontSize: 13,
                  }}
                >
                  <div
                    style={{
                      fontWeight: 600,
                      color: '#94a3b8',
                      marginBottom: 8,
                    }}
                  >
                    Example {idx + 1}
                  </div>
                  <div style={{ color: '#e2e8f0' }}>
                    <strong>Input:</strong>{' '}
                    <code style={{ color: '#93c5fd' }}>
                      {tc.inputData.replace(/\n/g, ' | ')}
                    </code>
                  </div>
                  <div style={{ marginTop: 4, color: '#e2e8f0' }}>
                    <strong>Output:</strong>{' '}
                    <code style={{ color: '#86efac' }}>
                      {tc.expectedOutput}
                    </code>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Right Pane: Monaco Editor (top) + Tabbed Console (bottom) */}
        <section
          style={{
            display: 'flex',
            flexDirection: 'column',
            gap: 8,
            minHeight: 0,
          }}
        >
          {/* Editor Card */}
          <div
            style={{
              flex: '1 1 62%',
              minHeight: 0,
              display: 'flex',
              flexDirection: 'column',
              background: '#1e1e1e',
              border: '1px solid #1f2937',
              borderRadius: 8,
              overflow: 'hidden',
            }}
          >
            <div
              style={{
                height: 42,
                padding: '0 12px',
                background: '#111827',
                borderBottom: '1px solid #1f2937',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                flexShrink: 0,
              }}
            >
              <select
                value={language}
                onChange={(e) => setLanguage(e.target.value)}
                style={{
                  background: '#1f2937',
                  color: '#f8fafc',
                  border: '1px solid #374151',
                  borderRadius: 5,
                  padding: '4px 10px',
                  fontSize: 13,
                  fontWeight: 500,
                }}
              >
                {LANGUAGES.map((lang) => (
                  <option key={lang.value} value={lang.value}>
                    {lang.label}
                  </option>
                ))}
              </select>

              <button
                type="button"
                onClick={handleResetCode}
                style={{
                  background: 'transparent',
                  color: '#94a3b8',
                  border: '1px solid #374151',
                  borderRadius: 5,
                  padding: '4px 10px',
                  fontSize: 12,
                  cursor: 'pointer',
                }}
              >
                Reset
              </button>
            </div>

            <div style={{ flex: 1, minHeight: 0 }}>
              <Editor
                height="100%"
                language={language}
                theme="vs-dark"
                value={currentCode}
                onChange={handleCodeChange}
                options={{
                  fontSize: 14,
                  minimap: { enabled: false },
                  scrollBeyondLastLine: false,
                  automaticLayout: true,
                  tabSize: 2,
                  padding: { top: 12, bottom: 12 },
                }}
              />
            </div>
          </div>

          {/* Console / Testcase Card */}
          <div
            style={{
              flex: '0 0 38%',
              minHeight: 190,
              display: 'flex',
              flexDirection: 'column',
              background: '#111827',
              border: '1px solid #1f2937',
              borderRadius: 8,
              overflow: 'hidden',
            }}
          >
            <div
              style={{
                height: 40,
                padding: '0 14px',
                borderBottom: '1px solid #1f2937',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                flexShrink: 0,
              }}
            >
              <div style={{ display: 'flex', gap: 16 }}>
                <button
                  type="button"
                  onClick={() => {
                    setConsoleTab('cases')
                    setActiveCaseIdx(0)
                  }}
                  style={{
                    background: 'none',
                    border: 'none',
                    color: consoleTab === 'cases' ? '#f8fafc' : '#64748b',
                    fontSize: 13,
                    fontWeight: 600,
                    cursor: 'pointer',
                    borderBottom:
                      consoleTab === 'cases'
                        ? '2px solid #3b82f6'
                        : '2px solid transparent',
                    padding: '9px 0',
                  }}
                >
                  Testcase
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setConsoleTab('result')
                    setActiveCaseIdx(0)
                  }}
                  style={{
                    background: 'none',
                    border: 'none',
                    color: consoleTab === 'result' ? '#f8fafc' : '#64748b',
                    fontSize: 13,
                    fontWeight: 600,
                    cursor: 'pointer',
                    borderBottom:
                      consoleTab === 'result'
                        ? '2px solid #3b82f6'
                        : '2px solid transparent',
                    padding: '9px 0',
                  }}
                >
                  Test Result
                </button>
              </div>

              {executionResult && (
                <span
                  style={{
                    fontSize: 12,
                    fontWeight: 700,
                    color:
                      executionResult.executionStatus === 'ACCEPTED'
                        ? '#4ade80'
                        : '#f87171',
                  }}
                >
                  {executionResult.executionStatus} (
                  {executionResult.passedCount}/{executionResult.totalCount})
                </span>
              )}
            </div>

            <div style={{ flex: 1, padding: 14, overflowY: 'auto' }}>
              {consoleTab === 'cases' ? (
                samples.length > 0 && activeSample ? (
                  <div
                    style={{
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 10,
                    }}
                  >
                    <div style={{ display: 'flex', gap: 8 }}>
                      {samples.map((tc, idx) => (
                        <button
                          key={tc.testCaseId}
                          type="button"
                          onClick={() => setActiveCaseIdx(idx)}
                          style={{
                            padding: '4px 10px',
                            borderRadius: 6,
                            border: 'none',
                            background:
                              idx === activeCaseIdx ? '#1f2937' : 'transparent',
                            color:
                              idx === activeCaseIdx ? '#f8fafc' : '#94a3b8',
                            fontSize: 12,
                            fontWeight: 600,
                            cursor: 'pointer',
                          }}
                        >
                          Case {idx + 1}
                        </button>
                      ))}
                    </div>
                    <div
                      style={{
                        background: '#0f172a',
                        padding: 10,
                        borderRadius: 6,
                        fontSize: 13,
                      }}
                    >
                      <div style={{ color: '#94a3b8', fontSize: 11 }}>
                        Input
                      </div>
                      <pre style={{ marginTop: 4, color: '#e2e8f0' }}>
                        {activeSample.inputData}
                      </pre>
                    </div>
                    <div
                      style={{
                        background: '#0f172a',
                        padding: 10,
                        borderRadius: 6,
                        fontSize: 13,
                      }}
                    >
                      <div style={{ color: '#94a3b8', fontSize: 11 }}>
                        Expected Output
                      </div>
                      <pre style={{ marginTop: 4, color: '#86efac' }}>
                        {activeSample.expectedOutput}
                      </pre>
                    </div>
                  </div>
                ) : (
                  <p style={{ fontSize: 13, color: '#94a3b8' }}>
                    No sample test cases available.
                  </p>
                )
              ) : error ? (
                <p style={{ fontSize: 13, color: '#f87171' }}>{error}</p>
              ) : !executionResult ? (
                <p style={{ fontSize: 13, color: '#94a3b8' }}>
                  Run or Submit your code to see test results here.
                </p>
              ) : (
                <div
                  style={{ display: 'flex', flexDirection: 'column', gap: 10 }}
                >
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                    {resultCases.map((r, idx) => (
                      <button
                        key={r.caseNumber}
                        type="button"
                        onClick={() => setActiveCaseIdx(idx)}
                        style={{
                          padding: '4px 10px',
                          borderRadius: 6,
                          border:
                            idx === activeCaseIdx
                              ? '1px solid #475569'
                              : '1px solid transparent',
                          background: '#1f2937',
                          color: r.passed ? '#4ade80' : '#f87171',
                          fontSize: 12,
                          fontWeight: 600,
                          cursor: 'pointer',
                        }}
                      >
                        ● Case {r.caseNumber}
                        {r.hidden ? ' (Hidden)' : ''}
                      </button>
                    ))}
                  </div>

                  {activeResult && (
                    <div
                      style={{
                        display: 'flex',
                        flexDirection: 'column',
                        gap: 8,
                        fontSize: 13,
                      }}
                    >
                      {activeResult.stderr && (
                        <pre
                          style={{
                            background: '#450a0a',
                            color: '#fecaca',
                            padding: 10,
                            borderRadius: 6,
                            whiteSpace: 'pre-wrap',
                            fontSize: 12,
                          }}
                        >
                          {activeResult.stderr}
                        </pre>
                      )}
                      {!activeResult.hidden && (
                        <>
                          <div
                            style={{
                              background: '#0f172a',
                              padding: 10,
                              borderRadius: 6,
                            }}
                          >
                            <div style={{ color: '#94a3b8', fontSize: 11 }}>
                              Output
                            </div>
                            <pre style={{ marginTop: 4, color: '#e2e8f0' }}>
                              {activeResult.actualOutput || '(empty)'}
                            </pre>
                          </div>
                          <div
                            style={{
                              background: '#0f172a',
                              padding: 10,
                              borderRadius: 6,
                            }}
                          >
                            <div style={{ color: '#94a3b8', fontSize: 11 }}>
                              Expected
                            </div>
                            <pre style={{ marginTop: 4, color: '#86efac' }}>
                              {activeResult.expectedOutput}
                            </pre>
                          </div>
                        </>
                      )}
                    </div>
                  )}
                </div>
              )}
            </div>
          </div>
        </section>
      </div>
    </div>
  )
}
