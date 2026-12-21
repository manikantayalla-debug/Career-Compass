import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import AssessmentTopbar from '../components/AssessmentTopbar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'
import useProctoring from '../hooks/useProctoring.js'

const LANGUAGES = [
  { label: 'Python', value: 'python' },
  { label: 'JavaScript', value: 'javascript' },
  { label: 'Java', value: 'java' },
]

export default function CodingAssessment() {
  const navigate = useNavigate()
  const [wantsToStart, setWantsToStart] = useState(false)
  const [starting, setStarting] = useState(false)
  const [session, setSession] = useState(null)
  const [activeProblemIdx, setActiveProblemIdx] = useState(0)
  const [language, setLanguage] = useState('python')
  const [codeByProblemLang, setCodeByProblemLang] = useState({})
  const [running, setRunning] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [executionResult, setExecutionResult] = useState(null)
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
    }
  }, [navigate])

  // Accidental refresh/close warning during active coding session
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
    } catch {
      setError('Unable to reach server. Please try again.')
    } finally {
      setStarting(false)
    }
  }

  const currentProblem = session?.problems?.[activeProblemIdx] || null
  const codeKey = currentProblem ? `${currentProblem.codingId}:${language}` : ''
  const currentCode = currentProblem
    ? (codeByProblemLang[codeKey] ??
      currentProblem.starterCode?.[language] ??
      '')
    : ''

  function handleCodeChange(nextCode) {
    if (!codeKey) return
    setCodeByProblemLang((prev) => ({ ...prev, [codeKey]: nextCode }))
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
        return null
      }
      setExecutionResult(data)
      return data
    } catch {
      setError('Unable to reach server during code execution.')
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
    await executeEndpoint('submit')
    setSubmitting(false)
  }

  function handleFinishCoding() {
    proctor.stopProctoring()
    setFinished(true)
    navigate('/')
  }

  if (finished) {
    return null
  }

  // Step 1: Coding assessment overview (no screen share popup yet)
  if (!wantsToStart && !session) {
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
              Solve practical coding problems in Python, JavaScript, or Java.
              Your code will be compiled and tested against sample and hidden
              test cases.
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
                <strong>Run Code:</strong> Test your solution against visible
                sample cases anytime.
              </li>
              <li>
                <strong>Submit Code:</strong> Evaluates against all sample +
                hidden test cases and updates your score.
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

  // Step 2: Proctoring setup gate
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

  const passedCount = executionResult?.passedCount ?? 0
  const totalCount = executionResult?.totalCount ?? 0
  const failedCount = Math.max(0, totalCount - passedCount)
  const firstSample = currentProblem.sampleTestCases?.[0]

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
              background: '#fef2f2',
            }}
          >
            <StatusBadge tone="red">
              PROCTORING VIOLATION ({proctor.strikeCount}/{proctor.maxStrikes})
            </StatusBadge>
            <h2
              className="cc-section-title"
              style={{ marginTop: 14, color: '#991b1b' }}
            >
              Return to Fullscreen Immediately
            </h2>
            <p
              style={{
                marginTop: 10,
                fontSize: 44,
                fontWeight: 700,
                lineHeight: 1.1,
                color: '#dc2626',
              }}
            >
              {proctor.graceSecondsLeft}s
            </p>
            <p
              className="portal-subtitle"
              style={{ marginTop: 10, color: '#7f1d1d' }}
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

      <div className="assessment-body">
        {proctor.warningMessage && (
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
            {proctor.warningMessage}
          </div>
        )}

        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 24,
            flexWrap: 'wrap',
          }}
        >
          <div>
            <h1 className="portal-title">
              Coding Assessment ({session.careerName})
            </h1>
            <p
              style={{
                marginTop: 6,
                fontSize: 14,
                fontWeight: 600,
                color: 'var(--cc-blue)',
              }}
            >
              Problem {activeProblemIdx + 1} of {session.problems.length} ·{' '}
              {currentProblem.technologyName} · Strikes: {proctor.strikeCount}/
              {proctor.maxStrikes}
            </p>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            {session.problems.length > 1 &&
              session.problems.map((p, idx) => (
                <button
                  key={p.codingId}
                  type="button"
                  onClick={() => {
                    setActiveProblemIdx(idx)
                    setExecutionResult(null)
                    setError('')
                  }}
                  className={`cc-btn cc-btn--sm ${
                    idx === activeProblemIdx
                      ? 'cc-btn--blue'
                      : 'cc-btn--outline'
                  }`}
                >
                  Problem {idx + 1}
                </button>
              ))}

            <button
              type="button"
              onClick={handleFinishCoding}
              className="cc-btn cc-btn--navy cc-btn--lg"
            >
              Finish Assessment
            </button>
          </div>
        </div>

        <div className="coding-layout">
          <section
            className="cc-card"
            style={{
              padding: 32,
              minHeight: 640,
              display: 'flex',
              flexDirection: 'column',
              gap: 20,
            }}
          >
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span
                  style={{
                    fontSize: 14,
                    fontWeight: 600,
                    color: 'var(--cc-blue)',
                  }}
                >
                  Problem Description
                </span>
                <StatusBadge tone="blue">
                  {currentProblem.difficulty}
                </StatusBadge>
              </div>
              <h2
                style={{
                  fontSize: 21,
                  fontWeight: 600,
                  lineHeight: '32px',
                  color: 'var(--cc-text)',
                }}
              >
                {currentProblem.title}
              </h2>
            </div>

            <p
              style={{
                fontSize: 15,
                lineHeight: '23px',
                color: 'var(--cc-text)',
              }}
            >
              {currentProblem.problemStatement}
            </p>

            <div>
              <h3
                style={{
                  fontSize: 14,
                  fontWeight: 600,
                  color: 'var(--cc-text)',
                }}
              >
                Input Format:
              </h3>
              <p
                style={{ marginTop: 6, fontSize: 14, color: 'var(--cc-muted)' }}
              >
                {currentProblem.inputFormat}
              </p>
            </div>

            <div>
              <h3
                style={{
                  fontSize: 14,
                  fontWeight: 600,
                  color: 'var(--cc-text)',
                }}
              >
                Output Format:
              </h3>
              <p
                style={{ marginTop: 6, fontSize: 14, color: 'var(--cc-muted)' }}
              >
                {currentProblem.outputFormat}
              </p>
            </div>

            {firstSample && (
              <div className="cc-grid-2">
                <div
                  style={{
                    background: 'var(--cc-bg)',
                    border: '1px solid var(--cc-border)',
                    borderRadius: 6,
                    padding: 16,
                  }}
                >
                  <p
                    style={{
                      fontSize: 13,
                      fontWeight: 600,
                      color: 'var(--cc-text)',
                    }}
                  >
                    Sample Input:
                  </p>
                  <pre
                    style={{
                      marginTop: 8,
                      fontSize: 14,
                      whiteSpace: 'pre-wrap',
                      color: 'var(--cc-text)',
                    }}
                  >
                    {firstSample.inputData}
                  </pre>
                </div>
                <div
                  style={{
                    background: 'var(--cc-bg)',
                    border: '1px solid var(--cc-border)',
                    borderRadius: 6,
                    padding: 16,
                  }}
                >
                  <p
                    style={{
                      fontSize: 13,
                      fontWeight: 600,
                      color: 'var(--cc-text)',
                    }}
                  >
                    Sample Output:
                  </p>
                  <pre
                    style={{
                      marginTop: 8,
                      fontSize: 14,
                      whiteSpace: 'pre-wrap',
                      color: 'var(--cc-text)',
                    }}
                  >
                    {firstSample.expectedOutput}
                  </pre>
                </div>
              </div>
            )}

            {currentProblem.constraints && (
              <div>
                <h3
                  style={{
                    fontSize: 14,
                    fontWeight: 600,
                    color: 'var(--cc-text)',
                  }}
                >
                  Constraints:
                </h3>
                <p
                  style={{
                    marginTop: 6,
                    fontSize: 14,
                    color: 'var(--cc-muted)',
                  }}
                >
                  {currentProblem.constraints}
                </p>
              </div>
            )}
          </section>

          <section
            style={{ display: 'flex', flexDirection: 'column', gap: 24 }}
          >
            <div className="cc-card" style={{ padding: 0, overflow: 'hidden' }}>
              <div
                style={{
                  height: 64,
                  padding: '0 16px',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  borderBottom: '1px solid var(--cc-border)',
                }}
              >
                <span
                  style={{
                    fontSize: 16,
                    fontWeight: 600,
                    color: 'var(--cc-text)',
                  }}
                >
                  Code Editor
                </span>
                <select
                  value={language}
                  onChange={(e) => setLanguage(e.target.value)}
                  className="cc-select"
                >
                  {LANGUAGES.map((lang) => (
                    <option key={lang.value} value={lang.value}>
                      {lang.label}
                    </option>
                  ))}
                </select>
              </div>

              <textarea
                value={currentCode}
                onChange={(e) => handleCodeChange(e.target.value)}
                spellCheck={false}
                className="coding-editor-area"
              />

              <div
                style={{
                  padding: 16,
                  display: 'flex',
                  justifyContent: 'flex-end',
                  gap: 12,
                  borderTop: '1px solid var(--cc-border)',
                }}
              >
                <button
                  type="button"
                  disabled={running || submitting}
                  onClick={handleRunCode}
                  className="cc-btn cc-btn--outline cc-btn--lg"
                >
                  {running ? 'Running...' : 'Run Code'}
                </button>
                <button
                  type="button"
                  disabled={running || submitting}
                  onClick={handleSubmitProblem}
                  className="cc-btn cc-btn--blue cc-btn--lg"
                >
                  {submitting ? 'Submitting...' : 'Submit Code'}
                </button>
              </div>
            </div>

            <div
              className="cc-card"
              style={{
                padding: 24,
                minHeight: 200,
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'space-between',
                gap: 12,
              }}
            >
              <div>
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                  }}
                >
                  <h2
                    style={{
                      fontSize: 16,
                      fontWeight: 600,
                      color: 'var(--cc-text)',
                    }}
                  >
                    Program output
                  </h2>
                  <span
                    style={{
                      fontSize: 12,
                      fontWeight: 500,
                      color: 'var(--cc-muted)',
                    }}
                  >
                    {executionResult?.executionStatus || 'Not run'}
                  </span>
                </div>

                {error && (
                  <p className="error" role="alert" style={{ marginTop: 10 }}>
                    {error}
                  </p>
                )}

                {!error && !executionResult && (
                  <p
                    style={{
                      marginTop: 10,
                      fontSize: 13,
                      color: 'var(--cc-muted)',
                    }}
                  >
                    Click Run Code to test against sample cases or Submit Code
                    to evaluate all test cases.
                  </p>
                )}

                {executionResult?.results?.length > 0 && (
                  <div
                    style={{
                      marginTop: 12,
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 8,
                    }}
                  >
                    {executionResult.results.map((r) => (
                      <div
                        key={r.caseNumber}
                        className="cc-card--soft"
                        style={{ padding: '10px 12px', fontSize: 13 }}
                      >
                        <div
                          style={{
                            display: 'flex',
                            justifyContent: 'space-between',
                            fontWeight: 600,
                          }}
                        >
                          <span>
                            Case #{r.caseNumber}
                            {r.hidden ? ' (Hidden)' : ''}
                          </span>
                          <span
                            style={{
                              color: r.passed
                                ? 'var(--cc-green-accent)'
                                : '#dc2626',
                            }}
                          >
                            {r.status}
                          </span>
                        </div>
                        {!r.hidden && (
                          <div
                            style={{ marginTop: 4, color: 'var(--cc-muted)' }}
                          >
                            Expected: <code>{r.expectedOutput}</code> · Output:{' '}
                            <code>{r.actualOutput || '(empty)'}</code>
                          </div>
                        )}
                        {r.stderr && (
                          <pre
                            style={{
                              marginTop: 6,
                              color: '#dc2626',
                              whiteSpace: 'pre-wrap',
                              fontSize: 12,
                            }}
                          >
                            {r.stderr}
                          </pre>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>

              <div
                style={{
                  background: 'var(--cc-bg)',
                  borderRadius: 6,
                  padding: 12,
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  fontSize: 13,
                }}
              >
                <span style={{ fontWeight: 600, color: 'var(--cc-text)' }}>
                  Test case results
                </span>
                <div style={{ display: 'flex', gap: 16, fontWeight: 500 }}>
                  <span style={{ color: 'var(--cc-green-accent)' }}>
                    Passed: {passedCount}
                  </span>
                  <span style={{ color: 'var(--cc-muted)' }}>
                    Failed: {failedCount}
                  </span>
                </div>
              </div>
            </div>
          </section>
        </div>
      </div>
    </div>
  )
}
