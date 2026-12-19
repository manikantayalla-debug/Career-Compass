import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import AssessmentTopbar from '../components/AssessmentTopbar.jsx'
import { codingAssessmentData } from '../data/mockData.js'

export default function CodingAssessment({ data = codingAssessmentData }) {
  const navigate = useNavigate()

  const [language, setLanguage] = useState('Python')
  const [code, setCode] = useState(data.problem.starterCode)
  const [outputStatus, setOutputStatus] = useState('Not run')
  const [outputText, setOutputText] = useState(
    'Run your code to see the output.'
  )
  const [passedCount, setPassedCount] = useState(0)
  const [failedCount, setFailedCount] = useState(0)

  // Later, call your backend code-runner endpoint here
  function handleRunCode() {
    setOutputStatus('Executed')
    setOutputText(
      'Sample Output: Even (demo mode — connect backend to run real code)'
    )
    setPassedCount(1)
    setFailedCount(0)
  }

  // Later, submit final code to backend and move to Skill Gap Analysis
  function handleSubmitCode() {
    navigate('/skill-gap')
  }

  return (
    <div className="assessment-shell">
      <AssessmentTopbar />

      <div className="assessment-body">
        {/* Top bar with title, timer, and submit button */}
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
            <h1 className="portal-title">{data.title}</h1>
            <p
              style={{
                marginTop: 6,
                fontSize: 14,
                fontWeight: 600,
                color: 'var(--cc-blue)',
              }}
            >
              {data.questionLabel}
            </p>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
            <div className="cc-card--soft" style={{ padding: '12px 20px' }}>
              <p
                style={{
                  fontSize: 12,
                  fontWeight: 500,
                  color: 'var(--cc-muted)',
                }}
              >
                Time remaining
              </p>
              <p
                style={{
                  fontSize: 26,
                  fontWeight: 600,
                  lineHeight: '39px',
                  color: 'var(--cc-text)',
                }}
              >
                {data.timeRemaining}
              </p>
            </div>

            <button
              type="button"
              onClick={handleSubmitCode}
              className="cc-btn cc-btn--navy cc-btn--lg"
            >
              Submit Assessment
            </button>
          </div>
        </div>

        {/* Left: Problem description | Right: Code editor + Output */}
        <div className="coding-layout">
          <section
            className="cc-card"
            style={{
              padding: 32,
              minHeight: 640,
              display: 'flex',
              flexDirection: 'column',
              gap: 24,
            }}
          >
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <span
                style={{
                  fontSize: 14,
                  fontWeight: 600,
                  color: 'var(--cc-blue)',
                }}
              >
                Problem Description
              </span>
              <h2
                style={{
                  fontSize: 21,
                  fontWeight: 600,
                  lineHeight: '32px',
                  color: 'var(--cc-text)',
                }}
              >
                {data.problem.title}
              </h2>
            </div>

            <p
              style={{
                fontSize: 15,
                lineHeight: '23px',
                color: 'var(--cc-text)',
              }}
            >
              {data.problem.description}
            </p>

            <div>
              <h3
                style={{
                  fontSize: 14,
                  fontWeight: 600,
                  color: 'var(--cc-text)',
                }}
              >
                Input:
              </h3>
              <p
                style={{ marginTop: 6, fontSize: 14, color: 'var(--cc-muted)' }}
              >
                {data.problem.input}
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
                Output:
              </h3>
              <p
                style={{ marginTop: 6, fontSize: 14, color: 'var(--cc-muted)' }}
              >
                {data.problem.output}
              </p>
            </div>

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
                <p
                  style={{
                    marginTop: 10,
                    fontSize: 15,
                    fontWeight: 500,
                    color: 'var(--cc-text)',
                  }}
                >
                  {data.problem.sampleInput}
                </p>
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
                <p
                  style={{
                    marginTop: 10,
                    fontSize: 15,
                    fontWeight: 500,
                    color: 'var(--cc-text)',
                  }}
                >
                  {data.problem.sampleOutput}
                </p>
              </div>
            </div>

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
                style={{ marginTop: 6, fontSize: 14, color: 'var(--cc-muted)' }}
              >
                {data.problem.constraints}
              </p>
            </div>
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
                  <option value="Python">Python</option>
                  <option value="JavaScript">JavaScript</option>
                  <option value="Java">Java</option>
                </select>
              </div>

              <textarea
                value={code}
                onChange={(e) => setCode(e.target.value)}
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
                  onClick={handleRunCode}
                  className="cc-btn cc-btn--outline cc-btn--lg"
                >
                  Run Code
                </button>
                <button
                  type="button"
                  onClick={handleSubmitCode}
                  className="cc-btn cc-btn--blue cc-btn--lg"
                >
                  Submit Code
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
                    {outputStatus}
                  </span>
                </div>
                <p
                  style={{
                    marginTop: 10,
                    fontSize: 13,
                    color: 'var(--cc-muted)',
                  }}
                >
                  {outputText}
                </p>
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
