import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import Editor from '@monaco-editor/react'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

const TASK_TYPE_LABEL = {
  READING_RESOURCE: 'Reading',
  MCQ_PRACTICE: 'MCQ Drill',
  CODING_CHALLENGE: 'Coding Challenge',
}

const MONACO_LANG = {
  python: 'python',
  javascript: 'javascript',
  java: 'java',
}

export default function LearningPractice() {
  const navigate = useNavigate()
  const [roadmap, setRoadmap] = useState(null)
  const [loading, setLoading] = useState(true)
  const [generating, setGenerating] = useState(false)
  const [togglingId, setTogglingId] = useState(null)
  const [filter, setFilter] = useState('all')
  const [error, setError] = useState('')

  // MCQ practice modal state
  const [mcqModal, setMcqModal] = useState(null)
  const [mcqAnswers, setMcqAnswers] = useState({})
  const [mcqSubmitting, setMcqSubmitting] = useState(false)
  const [mcqResult, setMcqResult] = useState(null)

  // Coding practice modal state
  const [codingModal, setCodingModal] = useState(null)
  const [codingLang, setCodingLang] = useState('python')
  const [codingCode, setCodingCode] = useState('')
  const [codingRunning, setCodingRunning] = useState(false)
  const [codingExec, setCodingExec] = useState(null)

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }
    let cancelled = false
    fetch('/api/roadmap', {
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
        if (!res.ok) {
          throw new Error('Failed to load personalized roadmap')
        }
        return res.json()
      })
      .then((data) => {
        if (!cancelled && data) setRoadmap(data)
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || 'Unable to load roadmap')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [navigate])

  async function handleRegenerate() {
    const token = localStorage.getItem('cc_token')
    if (!token) return
    setGenerating(true)
    setError('')
    try {
      const res = await fetch('/api/roadmap/generate', {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
      })
      const data = await res.json().catch(() => null)
      if (!res.ok) {
        throw new Error(data?.message || 'Unable to regenerate roadmap')
      }
      setRoadmap(data)
    } catch (err) {
      setError(err.message || 'Unable to regenerate roadmap')
    } finally {
      setGenerating(false)
    }
  }

  async function handleToggleTask(taskId) {
    const token = localStorage.getItem('cc_token')
    if (!token) return
    setTogglingId(taskId)
    setError('')
    try {
      const res = await fetch(`/api/roadmap/tasks/${taskId}/toggle`, {
        method: 'PATCH',
        headers: { Authorization: `Bearer ${token}` },
      })
      const data = await res.json().catch(() => null)
      if (!res.ok) {
        throw new Error(data?.message || 'Unable to update task status')
      }
      setRoadmap(data)
    } catch (err) {
      setError(err.message || 'Unable to update task status')
    } finally {
      setTogglingId(null)
    }
  }

  async function openMcqPractice(taskId) {
    const token = localStorage.getItem('cc_token')
    if (!token) return
    setError('')
    setMcqAnswers({})
    setMcqResult(null)
    try {
      const res = await fetch(`/api/roadmap/tasks/${taskId}/mcqs`, {
        headers: { Authorization: `Bearer ${token}` },
      })
      const data = await res.json().catch(() => null)
      if (!res.ok) {
        throw new Error(data?.message || 'Unable to load practice MCQs')
      }
      setMcqModal(data)
    } catch (err) {
      setError(err.message || 'Unable to load practice MCQs')
    }
  }

  async function submitMcqPractice() {
    if (!mcqModal) return
    const token = localStorage.getItem('cc_token')
    if (!token) return
    setMcqSubmitting(true)
    try {
      const res = await fetch(
        `/api/roadmap/tasks/${mcqModal.taskId}/mcqs/submit`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({ answers: mcqAnswers }),
        }
      )
      const data = await res.json().catch(() => null)
      if (!res.ok) {
        throw new Error(data?.message || 'Unable to submit practice MCQs')
      }
      setMcqResult(data)
      if (data.roadmap) setRoadmap(data.roadmap)
    } catch (err) {
      setError(err.message || 'Unable to submit practice MCQs')
    } finally {
      setMcqSubmitting(false)
    }
  }

  async function openCodingPractice(taskId) {
    const token = localStorage.getItem('cc_token')
    if (!token) return
    setError('')
    setCodingExec(null)
    try {
      const res = await fetch(`/api/roadmap/tasks/${taskId}/coding`, {
        headers: { Authorization: `Bearer ${token}` },
      })
      const data = await res.json().catch(() => null)
      if (!res.ok) {
        throw new Error(data?.message || 'Unable to load coding problem')
      }
      const starter = data.starterCode || {}
      const tech = (data.technologyName || '').toLowerCase()
      const preferredLang = tech.includes('javascript')
        ? 'javascript'
        : tech.includes('java')
          ? 'java'
          : tech.includes('python')
            ? 'python'
            : null
      const initialLang =
        preferredLang && starter[preferredLang]
          ? preferredLang
          : starter.python
            ? 'python'
            : starter.javascript
              ? 'javascript'
              : starter.java
                ? 'java'
                : 'python'
      setCodingLang(initialLang)
      setCodingCode(starter[initialLang] || '')
      setCodingModal({ taskId, problem: data })
      if (data?.title) {
        setRoadmap((prev) =>
          prev
            ? {
                ...prev,
                topics: (prev.topics || []).map((topic) => ({
                  ...topic,
                  tasks: (topic.tasks || []).map((t) =>
                    t.taskId === taskId ? { ...t, title: data.title } : t
                  ),
                })),
              }
            : prev
        )
      }
    } catch (err) {
      setError(err.message || 'Unable to load coding problem')
    }
  }

  function handleCodingLangChange(nextLang) {
    setCodingLang(nextLang)
    const starter = codingModal?.problem?.starterCode || {}
    setCodingCode(starter[nextLang] || '')
    setCodingExec(null)
  }

  async function executePracticeCoding(mode) {
    if (!codingModal) return
    const token = localStorage.getItem('cc_token')
    if (!token) return
    setCodingRunning(true)
    setCodingExec(null)
    try {
      const res = await fetch(
        `/api/roadmap/tasks/${codingModal.taskId}/coding/${mode}`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({ language: codingLang, code: codingCode }),
        }
      )
      const data = await res.json().catch(() => null)
      if (!res.ok) {
        throw new Error(data?.message || 'Code execution failed')
      }
      setCodingExec(data)
      if (data.roadmap) setRoadmap(data.roadmap)
    } catch (err) {
      setError(err.message || 'Code execution failed')
    } finally {
      setCodingRunning(false)
    }
  }

  const storedUser = (() => {
    try {
      return JSON.parse(localStorage.getItem('cc_user') || 'null')
    } catch {
      return null
    }
  })()

  const studentName = storedUser?.fullName || 'Student'
  const careerName = roadmap?.careerName || 'Not selected'
  const topics = roadmap?.topics || []
  const completedTasks = roadmap?.completedTasks ?? 0
  const totalTasks = roadmap?.totalTasks ?? 0
  const progressPct = roadmap?.completionPercentage ?? 0

  const visibleTopics = topics.filter((tp) => {
    if (filter === 'completed') return tp.status === 'COMPLETED'
    if (filter === 'pending') return tp.status !== 'COMPLETED'
    return true
  })

  return (
    <PortalLayout portal="student" variant="compact">
      <PortalHeader
        barTitle="Learning & Practice"
        title="Personalized Learning Roadmap"
        subtitle={`Targeted study plan for ${careerName} based on your assessment skill gaps.`}
        rightType="avatar"
        profile={{
          name: studentName,
          email: storedUser?.email || '',
          career: careerName,
        }}
        largeSubtitle
      />

      {error && (
        <div
          className="cc-card"
          style={{
            padding: 14,
            marginBottom: 16,
            borderColor: '#fecaca',
            background: '#fef2f2',
            color: '#b91c1c',
            fontSize: 13,
          }}
          role="alert"
        >
          {error}
        </div>
      )}

      {loading ? (
        <section className="cc-card" style={{ padding: 24 }}>
          <p className="portal-subtitle">
            Generating your personalized learning roadmap...
          </p>
        </section>
      ) : !roadmap?.hasRoadmap ? (
        <section className="cc-card" style={{ padding: 24 }}>
          <h2 style={{ fontSize: 18, fontWeight: 600, marginBottom: 8 }}>
            No Roadmap Yet
          </h2>
          <p
            style={{ fontSize: 14, color: 'var(--cc-muted)', marginBottom: 16 }}
          >
            Complete your Baseline MCQ and Coding assessments first so we can
            analyze your skill gaps and generate a personalized roadmap.
          </p>
          <Link to="/assessment/mcq" className="cc-btn cc-btn--navy">
            Take Baseline Assessment
          </Link>
        </section>
      ) : (
        <>
          <section
            className="cc-card"
            style={{ padding: 20, marginBottom: 20 }}
          >
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'flex-start',
                flexWrap: 'wrap',
                gap: 12,
                marginBottom: 12,
              }}
            >
              <div style={{ maxWidth: 680 }}>
                <div
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    gap: 8,
                    marginBottom: 6,
                  }}
                >
                  <h2 style={{ fontSize: 16, fontWeight: 600 }}>
                    Roadmap Completion ({completedTasks}/{totalTasks} tasks ·{' '}
                    {progressPct}%)
                  </h2>
                  {roadmap.aiModelUsed && (
                    <StatusBadge tone="grey">{roadmap.aiModelUsed}</StatusBadge>
                  )}
                </div>
                {roadmap.summary && (
                  <p
                    style={{
                      fontSize: 13,
                      color: 'var(--cc-muted)',
                      lineHeight: 1.5,
                    }}
                  >
                    {roadmap.summary}
                  </p>
                )}
              </div>

              <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                {roadmap.aiModelUsed === 'rule-based-fallback' && (
                  <button
                    type="button"
                    onClick={handleRegenerate}
                    disabled={generating}
                    className="cc-btn cc-btn--outline"
                  >
                    {generating ? 'Generating...' : 'Generate with AI'}
                  </button>
                )}
                <Link to="/reassessment" className="cc-btn cc-btn--navy">
                  Proceed to Reassessment
                </Link>
              </div>
            </div>
            <ProgressBar value={progressPct} size="lg" tone="navy" />
          </section>

          <div style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
            {['all', 'pending', 'completed'].map((tab) => (
              <button
                key={tab}
                type="button"
                onClick={() => setFilter(tab)}
                className={`cc-btn cc-btn--sm ${
                  filter === tab ? 'cc-btn--navy' : 'cc-btn--outline'
                }`}
              >
                {tab === 'all'
                  ? 'All Topics'
                  : tab === 'pending'
                    ? 'In Progress'
                    : 'Completed'}
              </button>
            ))}
          </div>

          <section style={{ display: 'grid', gap: 16 }}>
            {visibleTopics.map((topic) => {
              const priorityTone =
                topic.priority === 'HIGH'
                  ? 'red'
                  : topic.priority === 'MEDIUM'
                    ? 'blue'
                    : 'green'
              return (
                <article
                  key={topic.roadmapTopicId}
                  className="cc-card"
                  style={{ padding: 20, display: 'grid', gap: 14 }}
                >
                  <div
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      flexWrap: 'wrap',
                      gap: 10,
                    }}
                  >
                    <div>
                      <span
                        style={{
                          fontSize: 12,
                          fontWeight: 600,
                          color: 'var(--cc-muted)',
                          marginRight: 8,
                        }}
                      >
                        Step {topic.sequenceOrder}
                      </span>
                      <span style={{ fontSize: 16, fontWeight: 600 }}>
                        {topic.topicName}
                      </span>
                      <span
                        style={{
                          marginLeft: 8,
                          fontSize: 12,
                          color: 'var(--cc-muted)',
                        }}
                      >
                        ({topic.technologyName} · {topic.skillName})
                      </span>
                    </div>
                    <div
                      style={{ display: 'flex', gap: 8, alignItems: 'center' }}
                    >
                      <StatusBadge tone={priorityTone}>
                        {topic.priority} PRIORITY
                      </StatusBadge>
                      <StatusBadge
                        tone={topic.status === 'COMPLETED' ? 'green' : 'grey'}
                      >
                        {topic.completedTasksCount}/{topic.totalTasksCount} done
                      </StatusBadge>
                    </div>
                  </div>

                  <div style={{ display: 'grid', gap: 10 }}>
                    {topic.tasks.map((task) => (
                      <div
                        key={task.taskId}
                        style={{
                          padding: 14,
                          borderRadius: 8,
                          border: '1px solid var(--cc-border)',
                          background: task.completed
                            ? 'var(--cc-input-bg)'
                            : 'var(--cc-surface-elevated, var(--cc-surface))',
                          display: 'flex',
                          justifyContent: 'space-between',
                          alignItems: 'center',
                          flexWrap: 'wrap',
                          gap: 12,
                        }}
                      >
                        <div style={{ flex: 1, minWidth: 240 }}>
                          <div
                            style={{
                              display: 'flex',
                              alignItems: 'center',
                              gap: 8,
                              marginBottom: 4,
                              flexWrap: 'wrap',
                            }}
                          >
                            <StatusBadge tone="grey">
                              {TASK_TYPE_LABEL[task.taskType] || task.taskType}
                            </StatusBadge>
                            <span
                              style={{
                                fontWeight: 600,
                                fontSize: 14,
                                textDecoration: task.completed
                                  ? 'line-through'
                                  : 'none',
                              }}
                            >
                              {task.title}
                            </span>
                            {task.studentScore != null && (
                              <StatusBadge tone="blue">
                                Best: {Math.round(Number(task.studentScore))}%
                              </StatusBadge>
                            )}
                          </div>
                          {task.description && (
                            <p
                              style={{
                                fontSize: 13,
                                color: 'var(--cc-muted)',
                                lineHeight: 1.45,
                              }}
                            >
                              {task.description}
                            </p>
                          )}
                          {task.resourceUrl && (
                            <a
                              href={task.resourceUrl}
                              target="_blank"
                              rel="noreferrer"
                              style={{
                                display: 'inline-block',
                                marginTop: 6,
                                fontSize: 12,
                                color: '#2563eb',
                                fontWeight: 500,
                              }}
                            >
                              Open Learning Resource ↗
                            </a>
                          )}
                        </div>

                        <div
                          style={{
                            display: 'flex',
                            gap: 8,
                            alignItems: 'center',
                            flexWrap: 'wrap',
                          }}
                        >
                          {task.taskType === 'MCQ_PRACTICE' && (
                            <button
                              type="button"
                              onClick={() => openMcqPractice(task.taskId)}
                              className="cc-btn cc-btn--sm cc-btn--blue"
                            >
                              Start MCQ Drill
                            </button>
                          )}
                          {task.taskType === 'CODING_CHALLENGE' && (
                            <button
                              type="button"
                              onClick={() => openCodingPractice(task.taskId)}
                              className="cc-btn cc-btn--sm cc-btn--blue"
                            >
                              Solve in Editor
                            </button>
                          )}
                          <button
                            type="button"
                            disabled={togglingId === task.taskId}
                            onClick={() => handleToggleTask(task.taskId)}
                            className={`cc-btn cc-btn--sm ${
                              task.completed
                                ? 'cc-btn--outline'
                                : 'cc-btn--navy'
                            }`}
                          >
                            {togglingId === task.taskId
                              ? 'Saving...'
                              : task.completed
                                ? 'Completed ✓'
                                : 'Mark Complete'}
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                </article>
              )
            })}
          </section>
        </>
      )}

      {mcqModal && (
        <div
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
              maxWidth: 720,
              maxHeight: '88vh',
              overflowY: 'auto',
              padding: 24,
              display: 'grid',
              gap: 16,
            }}
          >
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
              }}
            >
              <div>
                <h2 style={{ fontSize: 18, fontWeight: 600 }}>
                  MCQ Drill: {mcqModal.topicName}
                </h2>
                <p style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                  Target score to auto-complete:{' '}
                  {mcqModal.targetScorePercentage}%
                </p>
              </div>
              <button
                type="button"
                className="cc-btn cc-btn--sm cc-btn--outline"
                onClick={() => setMcqModal(null)}
              >
                Close
              </button>
            </div>

            {mcqModal.questions.length === 0 ? (
              <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
                No practice MCQs found in the question bank for this topic yet.
              </p>
            ) : mcqResult ? (
              <div style={{ display: 'grid', gap: 12 }}>
                <div
                  className="cc-card--soft"
                  style={{
                    padding: 14,
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                  }}
                >
                  <div>
                    <strong>
                      Score: {mcqResult.correctCount}/{mcqResult.totalCount} (
                      {Math.round(Number(mcqResult.scorePercentage))}%)
                    </strong>
                    <p style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                      {mcqResult.passed
                        ? 'Target reached — task marked complete!'
                        : 'Below target — review the explanations and try again.'}
                    </p>
                  </div>
                  <StatusBadge tone={mcqResult.passed ? 'green' : 'red'}>
                    {mcqResult.passed ? 'PASSED' : 'TRY AGAIN'}
                  </StatusBadge>
                </div>

                {mcqResult.feedback.map((fb, idx) => (
                  <div
                    key={fb.questionId}
                    style={{
                      padding: 12,
                      borderRadius: 8,
                      border: `1px solid ${fb.correct ? 'var(--cc-green-accent)' : 'var(--cc-red-text)'}`,
                      background: fb.correct
                        ? 'var(--cc-green-bg)'
                        : 'var(--cc-red-bg)',
                      fontSize: 13,
                      display: 'grid',
                      gap: 4,
                    }}
                  >
                    <strong>
                      Q{idx + 1}. {fb.questionText}
                    </strong>
                    <span>
                      Your answer: {fb.selectedOptionId || 'None'} · Correct:{' '}
                      {fb.correctOptionId}
                    </span>
                    {fb.explanation && (
                      <span style={{ color: 'var(--cc-muted)' }}>
                        Explanation: {fb.explanation}
                      </span>
                    )}
                  </div>
                ))}
              </div>
            ) : (
              <>
                <div style={{ display: 'grid', gap: 14 }}>
                  {mcqModal.questions.map((q, idx) => (
                    <div
                      key={q.questionId}
                      style={{
                        padding: 14,
                        borderRadius: 8,
                        border: '1px solid var(--cc-border)',
                        display: 'grid',
                        gap: 8,
                      }}
                    >
                      <div style={{ fontWeight: 600, fontSize: 14 }}>
                        Q{idx + 1}. {q.questionText}
                      </div>
                      <div style={{ display: 'grid', gap: 6 }}>
                        {(q.options || []).map((opt) => (
                          <label
                            key={opt.id}
                            style={{
                              display: 'flex',
                              alignItems: 'center',
                              gap: 8,
                              fontSize: 13,
                              cursor: 'pointer',
                            }}
                          >
                            <input
                              type="radio"
                              name={`mcq-${q.questionId}`}
                              checked={mcqAnswers[q.questionId] === opt.id}
                              onChange={() =>
                                setMcqAnswers((prev) => ({
                                  ...prev,
                                  [q.questionId]: opt.id,
                                }))
                              }
                            />
                            <span>
                              <strong>{opt.id}.</strong> {opt.text}
                            </span>
                          </label>
                        ))}
                      </div>
                    </div>
                  ))}
                </div>
                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                  <button
                    type="button"
                    disabled={
                      mcqSubmitting || Object.keys(mcqAnswers).length === 0
                    }
                    onClick={submitMcqPractice}
                    className="cc-btn cc-btn--navy"
                  >
                    {mcqSubmitting ? 'Grading...' : 'Submit Answers'}
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      )}

      {codingModal && (
        <div
          style={{
            position: 'fixed',
            inset: 0,
            background: 'rgba(15, 23, 42, 0.6)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 16,
            zIndex: 1000,
          }}
        >
          <div
            className="cc-card"
            style={{
              width: '100%',
              maxWidth: 1040,
              maxHeight: '92vh',
              overflowY: 'auto',
              padding: 20,
              display: 'grid',
              gap: 14,
            }}
          >
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                flexWrap: 'wrap',
                gap: 10,
              }}
            >
              <div>
                <h2 style={{ fontSize: 18, fontWeight: 600 }}>
                  {codingModal.problem.title}
                </h2>
                <span style={{ fontSize: 12, color: 'var(--cc-muted)' }}>
                  {codingModal.problem.technologyName} ·{' '}
                  {codingModal.problem.topicName} ·{' '}
                  {codingModal.problem.difficulty}
                </span>
              </div>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <select
                  value={codingLang}
                  onChange={(e) => handleCodingLangChange(e.target.value)}
                  style={{
                    padding: '6px 10px',
                    borderRadius: 6,
                    border: '1px solid var(--cc-border-input)',
                    background: 'var(--cc-input-bg)',
                    color: 'var(--cc-text)',
                    fontSize: 13,
                  }}
                >
                  <option value="python">Python</option>
                  <option value="javascript">JavaScript</option>
                  <option value="java">Java</option>
                </select>
                <button
                  type="button"
                  className="cc-btn cc-btn--sm cc-btn--outline"
                  onClick={() => handleCodingLangChange(codingLang)}
                >
                  Reset Code
                </button>
                <button
                  type="button"
                  className="cc-btn cc-btn--sm cc-btn--outline"
                  onClick={() => setCodingModal(null)}
                >
                  Close
                </button>
              </div>
            </div>

            <div
              style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))',
                gap: 16,
              }}
            >
              <div
                style={{
                  display: 'grid',
                  gap: 10,
                  alignContent: 'start',
                  fontSize: 13,
                  color: 'var(--cc-text)',
                }}
              >
                <p style={{ whiteSpace: 'pre-wrap', lineHeight: 1.55 }}>
                  {codingModal.problem.problemStatement}
                </p>
                {codingModal.problem.constraints && (
                  <div>
                    <strong>Constraints:</strong>
                    <pre
                      style={{
                        marginTop: 4,
                        padding: 8,
                        background: 'var(--cc-input-bg)',
                        borderRadius: 6,
                        fontSize: 12,
                        whiteSpace: 'pre-wrap',
                      }}
                    >
                      {codingModal.problem.constraints}
                    </pre>
                  </div>
                )}
                {(codingModal.problem.sampleTestCases || [])
                  .slice(0, 3)
                  .map((tc, i) => (
                    <div
                      key={tc.testCaseId || i}
                      style={{
                        padding: 8,
                        background: 'var(--cc-input-bg)',
                        borderRadius: 6,
                        border: '1px solid var(--cc-border)',
                        fontSize: 12,
                      }}
                    >
                      <div>
                        <strong>Sample {i + 1} Input:</strong> {tc.inputData}
                      </div>
                      <div>
                        <strong>Expected:</strong> {tc.expectedOutput}
                      </div>
                    </div>
                  ))}
              </div>

              <div style={{ display: 'grid', gap: 10 }}>
                <div
                  style={{
                    border: '1px solid var(--cc-border)',
                    borderRadius: 8,
                    overflow: 'hidden',
                  }}
                >
                  <Editor
                    height="320px"
                    language={MONACO_LANG[codingLang] || 'python'}
                    theme="vs-dark"
                    value={codingCode}
                    onChange={(val) => setCodingCode(val ?? '')}
                    options={{
                      minimap: { enabled: false },
                      fontSize: 13,
                      scrollBeyondLastLine: false,
                    }}
                  />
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
                    disabled={codingRunning}
                    onClick={() => executePracticeCoding('run')}
                    className="cc-btn cc-btn--sm cc-btn--outline"
                  >
                    {codingRunning ? 'Running...' : 'Run Sample'}
                  </button>
                  <button
                    type="button"
                    disabled={codingRunning}
                    onClick={() => executePracticeCoding('submit')}
                    className="cc-btn cc-btn--sm cc-btn--navy"
                  >
                    {codingRunning ? 'Submitting...' : 'Submit Solution'}
                  </button>
                </div>

                {codingExec?.execution && (
                  <div
                    style={{
                      padding: 12,
                      borderRadius: 8,
                      border: '1px solid var(--cc-border)',
                      background: 'var(--cc-input-bg)',
                      fontSize: 13,
                      display: 'grid',
                      gap: 6,
                    }}
                  >
                    <div
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                      }}
                    >
                      <strong>
                        {codingExec.execution.executionStatus} (
                        {codingExec.execution.passedCount}/
                        {codingExec.execution.totalCount} passed)
                      </strong>
                      {codingExec.taskCompleted && (
                        <StatusBadge tone="green">Task Completed ✓</StatusBadge>
                      )}
                    </div>
                    {(codingExec.execution.results || []).map((r) => (
                      <div
                        key={r.caseNumber}
                        style={{
                          fontSize: 12,
                          padding: '6px 8px',
                          borderRadius: 6,
                          background: r.passed ? '#f0fdf4' : '#fef2f2',
                          border: `1px solid ${r.passed ? '#bbf7d0' : '#fecaca'}`,
                          color: r.passed ? '#15803d' : '#b91c1c',
                        }}
                      >
                        <div style={{ fontWeight: 600 }}>
                          Case {r.caseNumber}
                          {r.hidden ? ' (Hidden)' : ''}: {r.status}
                        </div>
                        {!r.hidden && (
                          <div
                            style={{
                              marginTop: 4,
                              color: '#334155',
                              fontFamily: 'monospace',
                              whiteSpace: 'pre-wrap',
                              wordBreak: 'break-word',
                            }}
                          >
                            <div>
                              <strong>Input:</strong> {r.inputData ?? ''}
                            </div>
                            <div>
                              <strong>Expected:</strong>{' '}
                              {r.expectedOutput ?? ''}
                            </div>
                            <div>
                              <strong>Your Output:</strong>{' '}
                              {r.actualOutput && r.actualOutput.length > 0
                                ? r.actualOutput
                                : '(empty)'}
                            </div>
                          </div>
                        )}
                        {!r.passed && r.stderr && (
                          <div
                            style={{
                              marginTop: 4,
                              fontFamily: 'monospace',
                              whiteSpace: 'pre-wrap',
                              wordBreak: 'break-word',
                            }}
                          >
                            <strong>Error:</strong> {r.stderr}
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </PortalLayout>
  )
}
