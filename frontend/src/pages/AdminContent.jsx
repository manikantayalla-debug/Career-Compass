import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import PortalLayout from '../components/PortalLayout.jsx'
import PortalHeader from '../components/PortalHeader.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function AdminContent() {
  const navigate = useNavigate()
  const [careers, setCareers] = useState([])
  const [content, setContent] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [sectionTab, setSectionTab] = useState('questions')
  const [activeTab, setActiveTab] = useState('mcq')
  const [search, setSearch] = useState('')
  const [togglingKey, setTogglingKey] = useState('')
  const [mcqModalOpen, setMcqModalOpen] = useState(false)
  const [editingMcqId, setEditingMcqId] = useState(null)
  const [mcqForm, setMcqForm] = useState(null)
  const [savingMcq, setSavingMcq] = useState(false)
  const [modalError, setModalError] = useState('')
  const [timeLimits, setTimeLimits] = useState({
    mcqDurationMinutes: 20,
    codingDurationMinutes: 30,
  })
  const [savingLimits, setSavingLimits] = useState(false)
  const [limitsSuccess, setLimitsSuccess] = useState('')
  const [codingModalOpen, setCodingModalOpen] = useState(false)
  const [editingCodingId, setEditingCodingId] = useState(null)
  const [codingForm, setCodingForm] = useState(null)
  const [savingCoding, setSavingCoding] = useState(false)
  const [codingModalError, setCodingModalError] = useState('')
  const [deletingKey, setDeletingKey] = useState('')
  const [careerModalOpen, setCareerModalOpen] = useState(false)
  const [careerForm, setCareerForm] = useState({
    name: '',
    description: '',
    careerType: 'TECH',
    initialTechnologyName: '',
    initialTechnologyDescription: '',
  })
  const [savingCareer, setSavingCareer] = useState(false)
  const [careerModalError, setCareerModalError] = useState('')
  const [techModalCareer, setTechModalCareer] = useState(null)
  const [techForm, setTechForm] = useState({
    name: '',
    description: '',
    defaultTopicName: '',
  })
  const [savingTech, setSavingTech] = useState(false)
  const [techModalError, setTechModalError] = useState('')

  useEffect(() => {
    const token = localStorage.getItem('cc_token')
    if (!token) {
      navigate('/login', { replace: true })
      return
    }

    let cancelled = false
    const headers = { Authorization: `Bearer ${token}` }

    Promise.all([
      fetch('/api/careers', { headers }),
      fetch('/api/admin/content', { headers }),
      fetch('/api/admin/settings/time-limits', { headers }),
    ])
      .then(async ([careersRes, contentRes, limitsRes]) => {
        if (
          careersRes.status === 401 ||
          contentRes.status === 401 ||
          limitsRes.status === 401
        ) {
          localStorage.removeItem('cc_token')
          localStorage.removeItem('cc_user')
          localStorage.removeItem('cc_onboarding_complete')
          navigate('/login', { replace: true })
          return
        }
        if (contentRes.status === 403 || limitsRes.status === 403) {
          navigate('/', { replace: true })
          return
        }
        if (careersRes.ok) {
          const data = await careersRes.json().catch(() => [])
          if (!cancelled) setCareers(Array.isArray(data) ? data : [])
        }
        if (contentRes.ok) {
          const payload = await contentRes.json().catch(() => null)
          if (!cancelled) setContent(payload)
        } else if (!cancelled) {
          setError('Unable to load question bank.')
        }
        if (limitsRes.ok) {
          const limits = await limitsRes.json().catch(() => null)
          if (!cancelled && limits) {
            setTimeLimits({
              mcqDurationMinutes: limits.mcqDurationMinutes ?? 20,
              codingDurationMinutes: limits.codingDurationMinutes ?? 30,
            })
          }
        }
      })
      .catch(() => {
        if (!cancelled) setError('Unable to reach server. Please try again.')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [navigate])

  async function handleToggleQuestion(type, id) {
    const token = localStorage.getItem('cc_token')
    if (!token) return
    const key = `${type}-${id}`
    setTogglingKey(key)
    setError('')
    try {
      const res = await fetch(`/api/admin/questions/${type}/${id}/toggle`, {
        method: 'PATCH',
        headers: { Authorization: `Bearer ${token}` },
      })
      if (!res.ok) {
        setError('Failed to update question status.')
        return
      }
      const updated = await res.json()
      setContent((prev) => {
        if (!prev) return prev
        if (type === 'mcq') {
          const mcqQuestions = prev.mcqQuestions.map((q) =>
            q.questionId === updated.questionId ? updated : q
          )
          return {
            ...prev,
            mcqQuestions,
            activeMcqCount: mcqQuestions.filter((q) => q.active).length,
          }
        }
        const codingQuestions = prev.codingQuestions.map((q) =>
          q.codingId === updated.codingId ? updated : q
        )
        return {
          ...prev,
          codingQuestions,
          activeCodingCount: codingQuestions.filter((q) => q.active).length,
        }
      })
    } catch {
      setError('Unable to reach server while updating question.')
    } finally {
      setTogglingKey('')
    }
  }

  async function refreshCareersAndContent(token) {
    const headers = { Authorization: `Bearer ${token}` }
    const [careersRes, contentRes] = await Promise.all([
      fetch('/api/careers', { headers }),
      fetch('/api/admin/content', { headers }),
    ])
    if (careersRes.ok) {
      const data = await careersRes.json().catch(() => [])
      setCareers(Array.isArray(data) ? data : [])
    }
    if (contentRes.ok) {
      const payload = await contentRes.json().catch(() => null)
      if (payload) setContent(payload)
    }
  }

  async function handleDeleteQuestion(type, id) {
    if (
      !window.confirm(
        `Delete this ${type === 'mcq' ? 'MCQ' : 'coding'} question permanently?`
      )
    ) {
      return
    }
    const token = localStorage.getItem('cc_token')
    if (!token) return
    const key = `${type}-${id}`
    setDeletingKey(key)
    setError('')
    try {
      const res = await fetch(`/api/admin/questions/${type}/${id}`, {
        method: 'DELETE',
        headers: { Authorization: `Bearer ${token}` },
      })
      if (!res.ok) {
        const data = await res.json().catch(() => ({}))
        setError(data.message || 'Unable to delete question.')
        return
      }
      setContent((prev) => {
        if (!prev) return prev
        if (type === 'mcq') {
          const mcqQuestions = prev.mcqQuestions.filter(
            (q) => q.questionId !== id
          )
          return {
            ...prev,
            mcqQuestions,
            totalMcqCount: mcqQuestions.length,
            activeMcqCount: mcqQuestions.filter((q) => q.active).length,
          }
        }
        const codingQuestions = prev.codingQuestions.filter(
          (q) => q.codingId !== id
        )
        return {
          ...prev,
          codingQuestions,
          totalCodingCount: codingQuestions.length,
          activeCodingCount: codingQuestions.filter((q) => q.active).length,
        }
      })
    } catch {
      setError('Unable to reach server.')
    } finally {
      setDeletingKey('')
    }
  }

  async function handleCreateCareer(e) {
    e.preventDefault()
    const token = localStorage.getItem('cc_token')
    if (!token) return
    setSavingCareer(true)
    setCareerModalError('')
    try {
      const res = await fetch('/api/admin/careers', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(careerForm),
      })
      const data = await res.json().catch(() => ({}))
      if (!res.ok) {
        setCareerModalError(data.message || 'Unable to create career track.')
        return
      }
      await refreshCareersAndContent(token)
      setCareerModalOpen(false)
      setCareerForm({
        name: '',
        description: '',
        careerType: 'TECH',
        initialTechnologyName: '',
        initialTechnologyDescription: '',
      })
    } catch {
      setCareerModalError('Unable to reach server.')
    } finally {
      setSavingCareer(false)
    }
  }

  async function handleAddTechnology(e) {
    e.preventDefault()
    if (!techModalCareer) return
    const token = localStorage.getItem('cc_token')
    if (!token) return
    setSavingTech(true)
    setTechModalError('')
    try {
      const res = await fetch(
        `/api/admin/careers/${techModalCareer.id}/technologies`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify(techForm),
        }
      )
      const data = await res.json().catch(() => ({}))
      if (!res.ok) {
        setTechModalError(data.message || 'Unable to add technology.')
        return
      }
      await refreshCareersAndContent(token)
      setTechModalCareer(null)
      setTechForm({ name: '', description: '', defaultTopicName: '' })
    } catch {
      setTechModalError('Unable to reach server.')
    } finally {
      setSavingTech(false)
    }
  }

  function openAddMcqModal() {
    const defaultTopicId = content?.topics?.[0]?.topicId || ''
    setEditingMcqId(null)
    setModalError('')
    setMcqForm({
      topicId: defaultTopicId,
      difficulty: 'MEDIUM',
      points: 1,
      questionText: '',
      options: [
        { id: 'A', text: '' },
        { id: 'B', text: '' },
        { id: 'C', text: '' },
        { id: 'D', text: '' },
      ],
      correctOptionId: 'A',
      explanation: '',
    })
    setMcqModalOpen(true)
  }

  function openEditMcqModal(q) {
    setEditingMcqId(q.questionId)
    setModalError('')
    const opts =
      q.options && q.options.length > 0
        ? q.options.map((o) => ({ id: o.id, text: o.text }))
        : [
            { id: 'A', text: '' },
            { id: 'B', text: '' },
            { id: 'C', text: '' },
            { id: 'D', text: '' },
          ]
    setMcqForm({
      topicId: q.topicId || content?.topics?.[0]?.topicId || '',
      difficulty: q.difficulty || 'MEDIUM',
      points: q.points || 1,
      questionText: q.questionText || '',
      options: opts,
      correctOptionId: q.correctOptionId || opts[0]?.id || 'A',
      explanation: q.explanation || '',
    })
    setMcqModalOpen(true)
  }

  async function handleSaveMcq(e) {
    e.preventDefault()
    if (!mcqForm) return
    const token = localStorage.getItem('cc_token')
    if (!token) return

    if (!mcqForm.topicId) {
      setModalError('Please select a topic.')
      return
    }
    const pointsNum = Number(mcqForm.points)
    if (!Number.isInteger(pointsNum) || pointsNum < 1 || pointsNum > 5) {
      setModalError('Points must be a whole number between 1 and 5.')
      return
    }
    if (!mcqForm.questionText.trim()) {
      setModalError('Question text is required.')
      return
    }
    const cleanOptions = mcqForm.options.map((o) => ({
      id: o.id,
      text: o.text.trim(),
    }))
    if (cleanOptions.some((o) => !o.text)) {
      setModalError('All 4 option fields must be filled in.')
      return
    }

    setSavingMcq(true)
    setModalError('')
    try {
      const url = editingMcqId
        ? `/api/admin/questions/mcq/${editingMcqId}`
        : '/api/admin/questions/mcq'
      const method = editingMcqId ? 'PUT' : 'POST'
      const res = await fetch(url, {
        method,
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          topicId: Number(mcqForm.topicId),
          difficulty: mcqForm.difficulty,
          points: Number(mcqForm.points) || 1,
          questionText: mcqForm.questionText.trim(),
          options: cleanOptions,
          correctOptionId: mcqForm.correctOptionId,
          explanation: mcqForm.explanation.trim() || null,
        }),
      })
      const payload = await res.json().catch(() => ({}))
      if (!res.ok) {
        setModalError(payload.message || 'Unable to save MCQ question.')
        return
      }
      setContent((prev) => {
        if (!prev) return prev
        const mcqQuestions = editingMcqId
          ? prev.mcqQuestions.map((q) =>
              q.questionId === payload.questionId ? payload : q
            )
          : [...prev.mcqQuestions, payload]
        return {
          ...prev,
          mcqQuestions,
          totalMcqCount: mcqQuestions.length,
          activeMcqCount: mcqQuestions.filter((q) => q.active).length,
        }
      })
      setMcqModalOpen(false)
    } catch {
      setModalError('Unable to reach server while saving question.')
    } finally {
      setSavingMcq(false)
    }
  }

  function openAddCodingModal() {
    const defaultTopicId = content?.topics?.[0]?.topicId || ''
    setEditingCodingId(null)
    setCodingModalError('')
    setCodingForm({
      topicId: defaultTopicId,
      title: '',
      difficulty: 'MEDIUM',
      points: 10,
      problemStatement: '',
      inputFormat: '',
      outputFormat: '',
      constraints: '',
      starterCode: { python: '', javascript: '', java: '' },
      testCases: [{ inputData: '', expectedOutput: '', hidden: false }],
    })
    setCodingModalOpen(true)
  }

  function openEditCodingModal(q) {
    setEditingCodingId(q.codingId)
    setCodingModalError('')
    setCodingForm({
      topicId: q.topicId || content?.topics?.[0]?.topicId || '',
      title: q.title || '',
      difficulty: q.difficulty || 'MEDIUM',
      points: q.points || 10,
      problemStatement: q.problemStatement || '',
      inputFormat: q.inputFormat || '',
      outputFormat: q.outputFormat || '',
      constraints: q.constraints || '',
      starterCode: {
        python: q.starterCode?.python || '',
        javascript: q.starterCode?.javascript || '',
        java: q.starterCode?.java || '',
      },
      testCases:
        q.testCases && q.testCases.length > 0
          ? q.testCases.map((tc) => ({
              testCaseId: tc.testCaseId || null,
              inputData: tc.inputData || '',
              expectedOutput: tc.expectedOutput || '',
              hidden: Boolean(tc.hidden),
            }))
          : [{ inputData: '', expectedOutput: '', hidden: false }],
    })
    setCodingModalOpen(true)
  }

  async function handleSaveCoding(e) {
    e.preventDefault()
    if (!codingForm) return
    const token = localStorage.getItem('cc_token')
    if (!token) return

    if (!codingForm.topicId) {
      setCodingModalError('Please select a topic.')
      return
    }
    const pointsNum = Number(codingForm.points)
    if (!Number.isInteger(pointsNum) || pointsNum < 1 || pointsNum > 25) {
      setCodingModalError('Points must be a whole number between 1 and 25.')
      return
    }
    if (
      !codingForm.title.trim() ||
      !codingForm.problemStatement.trim() ||
      !codingForm.inputFormat.trim() ||
      !codingForm.outputFormat.trim()
    ) {
      setCodingModalError(
        'Title, problem statement, input format, and output format are required.'
      )
      return
    }
    const cleanCases = codingForm.testCases.map((tc) => ({
      testCaseId: tc.testCaseId || null,
      inputData: tc.inputData.trim(),
      expectedOutput: tc.expectedOutput.trim(),
      hidden: Boolean(tc.hidden),
    }))
    if (
      cleanCases.length === 0 ||
      cleanCases.some((tc) => !tc.inputData || !tc.expectedOutput)
    ) {
      setCodingModalError(
        'At least one complete test case (input and expected output) is required.'
      )
      return
    }

    setSavingCoding(true)
    setCodingModalError('')
    try {
      const url = editingCodingId
        ? `/api/admin/questions/coding/${editingCodingId}`
        : '/api/admin/questions/coding'
      const method = editingCodingId ? 'PUT' : 'POST'
      const res = await fetch(url, {
        method,
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          topicId: Number(codingForm.topicId),
          title: codingForm.title.trim(),
          difficulty: codingForm.difficulty,
          points: pointsNum,
          problemStatement: codingForm.problemStatement.trim(),
          inputFormat: codingForm.inputFormat.trim(),
          outputFormat: codingForm.outputFormat.trim(),
          constraints: codingForm.constraints.trim() || null,
          starterCode: codingForm.starterCode,
          testCases: cleanCases,
        }),
      })
      const payload = await res.json().catch(() => ({}))
      if (!res.ok) {
        setCodingModalError(payload.message || 'Unable to save coding problem.')
        return
      }
      setContent((prev) => {
        if (!prev) return prev
        const codingQuestions = editingCodingId
          ? prev.codingQuestions.map((q) =>
              q.codingId === payload.codingId ? payload : q
            )
          : [...prev.codingQuestions, payload]
        return {
          ...prev,
          codingQuestions,
          totalCodingCount: codingQuestions.length,
          activeCodingCount: codingQuestions.filter((q) => q.active).length,
        }
      })
      setCodingModalOpen(false)
    } catch {
      setCodingModalError('Unable to reach server while saving coding problem.')
    } finally {
      setSavingCoding(false)
    }
  }

  async function handleSaveTimeLimits(e) {
    e.preventDefault()
    const token = localStorage.getItem('cc_token')
    if (!token) return
    const mcq = Number(timeLimits.mcqDurationMinutes)
    const coding = Number(timeLimits.codingDurationMinutes)
    if (
      !Number.isInteger(mcq) ||
      mcq < 5 ||
      mcq > 180 ||
      !Number.isInteger(coding) ||
      coding < 5 ||
      coding > 180
    ) {
      setError('Time limits must be whole numbers between 5 and 180 minutes.')
      return
    }
    setSavingLimits(true)
    setError('')
    setLimitsSuccess('')
    try {
      const res = await fetch('/api/admin/settings/time-limits', {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          mcqDurationMinutes: mcq,
          codingDurationMinutes: coding,
        }),
      })
      const payload = await res.json().catch(() => ({}))
      if (!res.ok) {
        setError(payload.message || 'Unable to save time limits.')
        return
      }
      setTimeLimits({
        mcqDurationMinutes: payload.mcqDurationMinutes,
        codingDurationMinutes: payload.codingDurationMinutes,
      })
      setLimitsSuccess('Assessment time limits saved.')
    } catch {
      setError('Unable to reach server while saving time limits.')
    } finally {
      setSavingLimits(false)
    }
  }

  const query = search.trim().toLowerCase()
  const filteredMcqs = (content?.mcqQuestions || []).filter(
    (q) =>
      !query ||
      q.questionText.toLowerCase().includes(query) ||
      q.technologyName.toLowerCase().includes(query) ||
      q.topicName.toLowerCase().includes(query)
  )
  const filteredCoding = (content?.codingQuestions || []).filter(
    (q) =>
      !query ||
      q.title.toLowerCase().includes(query) ||
      q.technologyName.toLowerCase().includes(query) ||
      q.topicName.toLowerCase().includes(query)
  )

  const uniqueTopics = (() => {
    const byLabel = new Map()
    for (const t of content?.topics || []) {
      const label = `${t.technologyName} · ${t.topicName}`
      if (
        !byLabel.has(label) ||
        (mcqForm && Number(mcqForm.topicId) === t.topicId) ||
        (codingForm && Number(codingForm.topicId) === t.topicId)
      ) {
        byLabel.set(label, t)
      }
    }
    return Array.from(byLabel.values())
  })()

  return (
    <PortalLayout portal="admin" variant="compact">
      <PortalHeader
        barTitle="Content Management"
        title="Content Management"
        subtitle="Manage career tracks, technologies, and active assessment questions."
        rightType="avatar"
      />

      <nav className="cc-subnav" aria-label="Content management sections">
        <button
          type="button"
          className={`cc-subnav-tab${sectionTab === 'questions' ? ' cc-subnav-tab--active' : ''}`}
          onClick={() => setSectionTab('questions')}
        >
          Question Bank
        </button>
        <button
          type="button"
          className={`cc-subnav-tab${sectionTab === 'tracks' ? ' cc-subnav-tab--active' : ''}`}
          onClick={() => setSectionTab('tracks')}
        >
          Career &amp; Technologies
        </button>
        <button
          type="button"
          className={`cc-subnav-tab${sectionTab === 'limits' ? ' cc-subnav-tab--active' : ''}`}
          onClick={() => setSectionTab('limits')}
        >
          Time Limit Settings
        </button>
      </nav>

      {error && (
        <div
          className="cc-card"
          role="alert"
          style={{
            padding: '12px 16px',
            marginBottom: 16,
            borderColor: '#ef4444',
            background: 'var(--cc-red-bg)',
            color: 'var(--cc-red-text)',
            fontSize: 14,
          }}
        >
          {error}
        </div>
      )}

      {sectionTab === 'limits' && (
        <section className="cc-card" style={{ padding: 24 }}>
          <h2 style={{ fontSize: 18, fontWeight: 600, marginBottom: 6 }}>
            Assessment Time Limits
          </h2>
          <p
            style={{ fontSize: 13, color: 'var(--cc-muted)', marginBottom: 16 }}
          >
            Set how many minutes students get for newly started MCQ and Coding
            assessments (5–180 minutes).
          </p>

          {limitsSuccess && (
            <div
              role="status"
              style={{
                padding: '10px 12px',
                borderRadius: 6,
                marginBottom: 14,
                background: 'var(--cc-green-bg)',
                color: 'var(--cc-green-text)',
                fontSize: 13,
              }}
            >
              {limitsSuccess}
            </div>
          )}

          <form
            onSubmit={handleSaveTimeLimits}
            style={{
              display: 'flex',
              flexWrap: 'wrap',
              alignItems: 'flex-end',
              gap: 14,
            }}
          >
            <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
              <span style={{ fontWeight: 600 }}>MCQ Time Limit (minutes)</span>
              <input
                type="number"
                min={5}
                max={180}
                step={1}
                className="cc-search-input"
                style={{ minWidth: 180 }}
                value={timeLimits.mcqDurationMinutes}
                onChange={(e) => {
                  setLimitsSuccess('')
                  setTimeLimits((prev) => ({
                    ...prev,
                    mcqDurationMinutes: e.target.value,
                  }))
                }}
              />
            </label>
            <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
              <span style={{ fontWeight: 600 }}>
                Coding Time Limit (minutes)
              </span>
              <input
                type="number"
                min={5}
                max={180}
                step={1}
                className="cc-search-input"
                style={{ minWidth: 180 }}
                value={timeLimits.codingDurationMinutes}
                onChange={(e) => {
                  setLimitsSuccess('')
                  setTimeLimits((prev) => ({
                    ...prev,
                    codingDurationMinutes: e.target.value,
                  }))
                }}
              />
            </label>
            <button
              type="submit"
              className="cc-btn cc-btn--navy"
              disabled={savingLimits}
            >
              {savingLimits ? 'Saving...' : 'Save Time Limits'}
            </button>
          </form>
        </section>
      )}

      {sectionTab === 'tracks' && (
        <section className="cc-card" style={{ padding: 24 }}>
          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              flexWrap: 'wrap',
              gap: 12,
              marginBottom: 14,
            }}
          >
            <h2 style={{ fontSize: 18, fontWeight: 600 }}>
              Career Tracks &amp; Technologies
            </h2>
            <button
              type="button"
              className="cc-btn cc-btn--navy"
              onClick={() => {
                setCareerModalError('')
                setCareerModalOpen(true)
              }}
            >
              + Create Career Track
            </button>
          </div>

          {loading ? (
            <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
              Loading career tracks...
            </p>
          ) : careers.length === 0 ? (
            <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
              No career tracks loaded. Make sure you are signed in and the
              backend is running.
            </p>
          ) : (
            <div style={{ display: 'grid', gap: 16 }}>
              {careers.map((career) => (
                <div
                  key={career.id}
                  style={{
                    padding: 16,
                    borderRadius: 8,
                    border: '1px solid var(--cc-border)',
                  }}
                >
                  <div
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      gap: 10,
                      flexWrap: 'wrap',
                      marginBottom: 8,
                    }}
                  >
                    <h3 style={{ fontSize: 16, fontWeight: 600 }}>
                      {career.name}
                    </h3>
                    <div
                      style={{ display: 'flex', alignItems: 'center', gap: 8 }}
                    >
                      <StatusBadge tone="blue">{career.type}</StatusBadge>
                      <button
                        type="button"
                        className="cc-btn cc-btn--sm cc-btn--outline"
                        onClick={() => {
                          setTechModalError('')
                          setTechForm({
                            name: '',
                            description: '',
                            defaultTopicName: '',
                          })
                          setTechModalCareer(career)
                        }}
                      >
                        + Add Technology
                      </button>
                    </div>
                  </div>
                  <p
                    style={{
                      fontSize: 13,
                      color: 'var(--cc-muted)',
                      marginBottom: 12,
                    }}
                  >
                    {career.description}
                  </p>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                    {career.technologies?.map((tech) => (
                      <StatusBadge key={tech.id} tone="grey">
                        {tech.name}
                      </StatusBadge>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      )}

      {sectionTab === 'questions' && (
        <section className="cc-card" style={{ padding: 24 }}>
          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              flexWrap: 'wrap',
              gap: 12,
              marginBottom: 16,
            }}
          >
            <div>
              <h2 style={{ fontSize: 18, fontWeight: 600 }}>Question Bank</h2>
              {content && (
                <p
                  style={{
                    fontSize: 13,
                    color: 'var(--cc-muted)',
                    marginTop: 4,
                  }}
                >
                  MCQ: {content.activeMcqCount}/{content.totalMcqCount} active ·
                  Coding: {content.activeCodingCount}/{content.totalCodingCount}{' '}
                  active
                </p>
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
              <input
                type="search"
                className="cc-search-input"
                placeholder="Filter by tech, topic, or title..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
              <button
                type="button"
                className={`cc-btn ${activeTab === 'mcq' ? 'cc-btn--navy' : 'cc-btn--outline'}`}
                onClick={() => setActiveTab('mcq')}
              >
                MCQ ({filteredMcqs.length})
              </button>
              <button
                type="button"
                className={`cc-btn ${activeTab === 'coding' ? 'cc-btn--navy' : 'cc-btn--outline'}`}
                onClick={() => setActiveTab('coding')}
              >
                Coding ({filteredCoding.length})
              </button>
              {activeTab === 'mcq' ? (
                <button
                  type="button"
                  className="cc-btn cc-btn--navy"
                  disabled={!content?.topics?.length}
                  onClick={openAddMcqModal}
                >
                  + Add MCQ
                </button>
              ) : (
                <button
                  type="button"
                  className="cc-btn cc-btn--navy"
                  disabled={!content?.topics?.length}
                  onClick={openAddCodingModal}
                >
                  + Add Coding
                </button>
              )}
            </div>
          </div>

          {loading ? (
            <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
              Loading question bank...
            </p>
          ) : activeTab === 'mcq' ? (
            filteredMcqs.length === 0 ? (
              <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
                No matching MCQ questions found.
              </p>
            ) : (
              <div style={{ display: 'grid', gap: 10 }}>
                {filteredMcqs.map((q) => (
                  <div
                    key={q.questionId}
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      padding: '12px 16px',
                      borderRadius: 8,
                      border: '1px solid var(--cc-border)',
                      gap: 12,
                      flexWrap: 'wrap',
                    }}
                  >
                    <div style={{ flex: 1, minWidth: 240 }}>
                      <div style={{ fontSize: 14, fontWeight: 600 }}>
                        {q.questionText}
                      </div>
                      <div
                        style={{
                          fontSize: 12,
                          color: 'var(--cc-muted)',
                          marginTop: 4,
                        }}
                      >
                        {q.technologyName} · {q.topicName} · {q.difficulty} ·{' '}
                        {q.points} pt
                      </div>
                    </div>
                    <div
                      style={{ display: 'flex', alignItems: 'center', gap: 10 }}
                    >
                      <StatusBadge tone={q.active ? 'green' : 'grey'}>
                        {q.active ? 'Active' : 'Inactive'}
                      </StatusBadge>
                      <button
                        type="button"
                        className="cc-btn cc-btn--outline"
                        onClick={() => openEditMcqModal(q)}
                        style={{ padding: '6px 12px', fontSize: 12 }}
                      >
                        Edit
                      </button>
                      <button
                        type="button"
                        className="cc-btn cc-btn--outline"
                        disabled={togglingKey === `mcq-${q.questionId}`}
                        onClick={() =>
                          handleToggleQuestion('mcq', q.questionId)
                        }
                        style={{ padding: '6px 12px', fontSize: 12 }}
                      >
                        {q.active ? 'Disable' : 'Enable'}
                      </button>
                      <button
                        type="button"
                        className="cc-btn cc-btn--danger-outline"
                        disabled={deletingKey === `mcq-${q.questionId}`}
                        onClick={() =>
                          handleDeleteQuestion('mcq', q.questionId)
                        }
                        style={{ padding: '6px 12px', fontSize: 12 }}
                      >
                        {deletingKey === `mcq-${q.questionId}`
                          ? 'Deleting...'
                          : 'Delete'}
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )
          ) : filteredCoding.length === 0 ? (
            <p style={{ fontSize: 14, color: 'var(--cc-muted)' }}>
              No matching coding problems found.
            </p>
          ) : (
            <div style={{ display: 'grid', gap: 10 }}>
              {filteredCoding.map((q) => (
                <div
                  key={q.codingId}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    padding: '12px 16px',
                    borderRadius: 8,
                    border: '1px solid var(--cc-border)',
                    gap: 12,
                    flexWrap: 'wrap',
                  }}
                >
                  <div style={{ flex: 1, minWidth: 240 }}>
                    <div style={{ fontSize: 14, fontWeight: 600 }}>
                      {q.title}
                    </div>
                    <div
                      style={{
                        fontSize: 12,
                        color: 'var(--cc-muted)',
                        marginTop: 4,
                      }}
                    >
                      {q.technologyName} · {q.topicName} · {q.difficulty} ·{' '}
                      {q.points} pts
                    </div>
                  </div>
                  <div
                    style={{ display: 'flex', alignItems: 'center', gap: 10 }}
                  >
                    <StatusBadge tone={q.active ? 'green' : 'grey'}>
                      {q.active ? 'Active' : 'Inactive'}
                    </StatusBadge>
                    <button
                      type="button"
                      className="cc-btn cc-btn--outline"
                      onClick={() => openEditCodingModal(q)}
                      style={{ padding: '6px 12px', fontSize: 12 }}
                    >
                      Edit
                    </button>
                    <button
                      type="button"
                      className="cc-btn cc-btn--outline"
                      disabled={togglingKey === `coding-${q.codingId}`}
                      onClick={() => handleToggleQuestion('coding', q.codingId)}
                      style={{ padding: '6px 12px', fontSize: 12 }}
                    >
                      {q.active ? 'Disable' : 'Enable'}
                    </button>
                    <button
                      type="button"
                      className="cc-btn cc-btn--danger-outline"
                      disabled={deletingKey === `coding-${q.codingId}`}
                      onClick={() => handleDeleteQuestion('coding', q.codingId)}
                      style={{ padding: '6px 12px', fontSize: 12 }}
                    >
                      {deletingKey === `coding-${q.codingId}`
                        ? 'Deleting...'
                        : 'Delete'}
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      )}

      {mcqModalOpen && mcqForm && (
        <div
          role="dialog"
          aria-modal="true"
          onClick={() => !savingMcq && setMcqModalOpen(false)}
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 1000,
            background: 'rgba(0, 0, 0, 0.72)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 24,
          }}
        >
          <div
            className="cc-card"
            onClick={(e) => e.stopPropagation()}
            style={{
              padding: 24,
              maxWidth: 620,
              width: '100%',
              maxHeight: '90vh',
              overflowY: 'auto',
            }}
          >
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                marginBottom: 16,
              }}
            >
              <h3 style={{ fontSize: 18, fontWeight: 600 }}>
                {editingMcqId ? 'Edit MCQ Question' : 'Add MCQ Question'}
              </h3>
            </div>

            {modalError && (
              <div
                role="alert"
                style={{
                  padding: '10px 12px',
                  borderRadius: 6,
                  marginBottom: 14,
                  background: 'var(--cc-red-bg)',
                  color: 'var(--cc-red-text)',
                  fontSize: 13,
                }}
              >
                {modalError}
              </div>
            )}

            <form onSubmit={handleSaveMcq} style={{ display: 'grid', gap: 14 }}>
              <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                <span style={{ fontWeight: 600 }}>Topic</span>
                <select
                  className="cc-search-input"
                  value={mcqForm.topicId}
                  onChange={(e) =>
                    setMcqForm((prev) => ({ ...prev, topicId: e.target.value }))
                  }
                >
                  {uniqueTopics.map((t) => (
                    <option key={t.topicId} value={t.topicId}>
                      {t.technologyName} · {t.topicName}
                    </option>
                  ))}
                </select>
              </label>

              <div
                style={{
                  display: 'grid',
                  gridTemplateColumns: '1fr 120px',
                  gap: 12,
                }}
              >
                <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                  <span style={{ fontWeight: 600 }}>Difficulty</span>
                  <select
                    className="cc-search-input"
                    style={{ minWidth: 0 }}
                    value={mcqForm.difficulty}
                    onChange={(e) =>
                      setMcqForm((prev) => ({
                        ...prev,
                        difficulty: e.target.value,
                      }))
                    }
                  >
                    <option value="EASY">EASY</option>
                    <option value="MEDIUM">MEDIUM</option>
                    <option value="HARD">HARD</option>
                  </select>
                </label>
                <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                  <span style={{ fontWeight: 600 }}>Points (1–5)</span>
                  <input
                    type="number"
                    min={1}
                    max={5}
                    step={1}
                    className="cc-search-input"
                    style={{ minWidth: 0 }}
                    value={mcqForm.points}
                    onChange={(e) =>
                      setMcqForm((prev) => ({
                        ...prev,
                        points: e.target.value,
                      }))
                    }
                  />
                </label>
              </div>

              <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                <span style={{ fontWeight: 600 }}>Question Text</span>
                <textarea
                  rows={3}
                  className="cc-search-input"
                  style={{ width: '100%', resize: 'vertical' }}
                  value={mcqForm.questionText}
                  onChange={(e) =>
                    setMcqForm((prev) => ({
                      ...prev,
                      questionText: e.target.value,
                    }))
                  }
                  placeholder="Enter the MCQ question..."
                />
              </label>

              <div style={{ display: 'grid', gap: 8 }}>
                <span style={{ fontSize: 13, fontWeight: 600 }}>
                  Options &amp; Correct Answer
                </span>
                {mcqForm.options.map((opt, idx) => (
                  <div
                    key={opt.id}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 10,
                    }}
                  >
                    <input
                      type="radio"
                      name="correctOptionId"
                      checked={mcqForm.correctOptionId === opt.id}
                      onChange={() =>
                        setMcqForm((prev) => ({
                          ...prev,
                          correctOptionId: opt.id,
                        }))
                      }
                      aria-label={`Mark option ${opt.id} as correct`}
                    />
                    <span style={{ fontWeight: 600, fontSize: 13, width: 18 }}>
                      {opt.id}
                    </span>
                    <input
                      type="text"
                      className="cc-search-input"
                      style={{ flex: 1, minWidth: 0 }}
                      value={opt.text}
                      placeholder={`Option ${opt.id}`}
                      onChange={(e) => {
                        const text = e.target.value
                        setMcqForm((prev) => ({
                          ...prev,
                          options: prev.options.map((item, i) =>
                            i === idx ? { ...item, text } : item
                          ),
                        }))
                      }}
                    />
                  </div>
                ))}
              </div>

              <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                <span style={{ fontWeight: 600 }}>Explanation (optional)</span>
                <textarea
                  rows={2}
                  className="cc-search-input"
                  style={{ width: '100%', resize: 'vertical' }}
                  value={mcqForm.explanation}
                  onChange={(e) =>
                    setMcqForm((prev) => ({
                      ...prev,
                      explanation: e.target.value,
                    }))
                  }
                  placeholder="Why is the correct option right?"
                />
              </label>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'flex-end',
                  gap: 10,
                  marginTop: 6,
                }}
              >
                <button
                  type="button"
                  className="cc-btn cc-btn--outline"
                  disabled={savingMcq}
                  onClick={() => setMcqModalOpen(false)}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="cc-btn cc-btn--navy"
                  disabled={savingMcq}
                >
                  {savingMcq
                    ? 'Saving...'
                    : editingMcqId
                      ? 'Save Changes'
                      : 'Create MCQ'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {codingModalOpen && codingForm && (
        <div
          role="dialog"
          aria-modal="true"
          onClick={() => !savingCoding && setCodingModalOpen(false)}
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 1000,
            background: 'rgba(0, 0, 0, 0.72)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 24,
          }}
        >
          <div
            className="cc-card"
            onClick={(e) => e.stopPropagation()}
            style={{
              padding: 24,
              maxWidth: 700,
              width: '100%',
              maxHeight: '90vh',
              overflowY: 'auto',
            }}
          >
            <h3 style={{ fontSize: 18, fontWeight: 600, marginBottom: 16 }}>
              {editingCodingId ? 'Edit Coding Problem' : 'Add Coding Problem'}
            </h3>

            {codingModalError && (
              <div
                role="alert"
                style={{
                  padding: '10px 12px',
                  borderRadius: 6,
                  marginBottom: 14,
                  background: 'var(--cc-red-bg)',
                  color: 'var(--cc-red-text)',
                  fontSize: 13,
                }}
              >
                {codingModalError}
              </div>
            )}

            <form
              onSubmit={handleSaveCoding}
              style={{ display: 'grid', gap: 14 }}
            >
              <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                <span style={{ fontWeight: 600 }}>Topic</span>
                <select
                  className="cc-search-input"
                  value={codingForm.topicId}
                  onChange={(e) =>
                    setCodingForm((prev) => ({
                      ...prev,
                      topicId: e.target.value,
                    }))
                  }
                >
                  {uniqueTopics.map((t) => (
                    <option key={t.topicId} value={t.topicId}>
                      {t.technologyName} · {t.topicName}
                    </option>
                  ))}
                </select>
              </label>

              <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                <span style={{ fontWeight: 600 }}>Title</span>
                <input
                  type="text"
                  className="cc-search-input"
                  style={{ width: '100%' }}
                  value={codingForm.title}
                  onChange={(e) =>
                    setCodingForm((prev) => ({
                      ...prev,
                      title: e.target.value,
                    }))
                  }
                  placeholder="e.g. Two Sum"
                />
              </label>

              <div
                style={{
                  display: 'grid',
                  gridTemplateColumns: '1fr 140px',
                  gap: 12,
                }}
              >
                <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                  <span style={{ fontWeight: 600 }}>Difficulty</span>
                  <select
                    className="cc-search-input"
                    style={{ minWidth: 0 }}
                    value={codingForm.difficulty}
                    onChange={(e) =>
                      setCodingForm((prev) => ({
                        ...prev,
                        difficulty: e.target.value,
                      }))
                    }
                  >
                    <option value="EASY">EASY</option>
                    <option value="MEDIUM">MEDIUM</option>
                    <option value="HARD">HARD</option>
                  </select>
                </label>
                <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                  <span style={{ fontWeight: 600 }}>Points (1–25)</span>
                  <input
                    type="number"
                    min={1}
                    max={25}
                    step={1}
                    className="cc-search-input"
                    style={{ minWidth: 0 }}
                    value={codingForm.points}
                    onChange={(e) =>
                      setCodingForm((prev) => ({
                        ...prev,
                        points: e.target.value,
                      }))
                    }
                  />
                </label>
              </div>

              <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                <span style={{ fontWeight: 600 }}>Problem Statement</span>
                <textarea
                  rows={3}
                  className="cc-search-input"
                  style={{ width: '100%', resize: 'vertical' }}
                  value={codingForm.problemStatement}
                  onChange={(e) =>
                    setCodingForm((prev) => ({
                      ...prev,
                      problemStatement: e.target.value,
                    }))
                  }
                />
              </label>

              <div
                style={{
                  display: 'grid',
                  gridTemplateColumns: '1fr 1fr',
                  gap: 12,
                }}
              >
                <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                  <span style={{ fontWeight: 600 }}>Input Format</span>
                  <input
                    type="text"
                    className="cc-search-input"
                    style={{ minWidth: 0 }}
                    value={codingForm.inputFormat}
                    onChange={(e) =>
                      setCodingForm((prev) => ({
                        ...prev,
                        inputFormat: e.target.value,
                      }))
                    }
                  />
                </label>
                <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                  <span style={{ fontWeight: 600 }}>Output Format</span>
                  <input
                    type="text"
                    className="cc-search-input"
                    style={{ minWidth: 0 }}
                    value={codingForm.outputFormat}
                    onChange={(e) =>
                      setCodingForm((prev) => ({
                        ...prev,
                        outputFormat: e.target.value,
                      }))
                    }
                  />
                </label>
              </div>

              <label style={{ display: 'grid', gap: 6, fontSize: 13 }}>
                <span style={{ fontWeight: 600 }}>Constraints (optional)</span>
                <input
                  type="text"
                  className="cc-search-input"
                  style={{ width: '100%' }}
                  value={codingForm.constraints}
                  onChange={(e) =>
                    setCodingForm((prev) => ({
                      ...prev,
                      constraints: e.target.value,
                    }))
                  }
                />
              </label>

              <div style={{ display: 'grid', gap: 8 }}>
                <span style={{ fontSize: 13, fontWeight: 600 }}>
                  Starter Code (optional)
                </span>
                {['python', 'javascript', 'java'].map((lang) => (
                  <label
                    key={lang}
                    style={{ display: 'grid', gap: 4, fontSize: 12 }}
                  >
                    <span
                      style={{
                        color: 'var(--cc-muted)',
                        textTransform: 'capitalize',
                      }}
                    >
                      {lang}
                    </span>
                    <textarea
                      rows={2}
                      className="cc-search-input"
                      style={{
                        width: '100%',
                        fontFamily: 'monospace',
                        resize: 'vertical',
                      }}
                      value={codingForm.starterCode[lang] || ''}
                      onChange={(e) => {
                        const val = e.target.value
                        setCodingForm((prev) => ({
                          ...prev,
                          starterCode: { ...prev.starterCode, [lang]: val },
                        }))
                      }}
                    />
                  </label>
                ))}
              </div>

              <div style={{ display: 'grid', gap: 8 }}>
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                  }}
                >
                  <span style={{ fontSize: 13, fontWeight: 600 }}>
                    Test Cases
                  </span>
                  <button
                    type="button"
                    className="cc-btn cc-btn--outline"
                    style={{ padding: '4px 10px', fontSize: 12 }}
                    onClick={() =>
                      setCodingForm((prev) => ({
                        ...prev,
                        testCases: [
                          ...prev.testCases,
                          { inputData: '', expectedOutput: '', hidden: true },
                        ],
                      }))
                    }
                  >
                    + Add Test Case
                  </button>
                </div>

                {codingForm.testCases.map((tc, idx) => (
                  <div
                    key={idx}
                    style={{
                      padding: 10,
                      borderRadius: 6,
                      border: '1px solid var(--cc-border)',
                      display: 'grid',
                      gap: 8,
                    }}
                  >
                    <div
                      style={{
                        display: 'grid',
                        gridTemplateColumns: '1fr 1fr',
                        gap: 8,
                      }}
                    >
                      <input
                        type="text"
                        className="cc-search-input"
                        style={{ minWidth: 0 }}
                        placeholder="Input"
                        value={tc.inputData}
                        onChange={(e) => {
                          const val = e.target.value
                          setCodingForm((prev) => ({
                            ...prev,
                            testCases: prev.testCases.map((item, i) =>
                              i === idx ? { ...item, inputData: val } : item
                            ),
                          }))
                        }}
                      />
                      <input
                        type="text"
                        className="cc-search-input"
                        style={{ minWidth: 0 }}
                        placeholder="Expected Output"
                        value={tc.expectedOutput}
                        onChange={(e) => {
                          const val = e.target.value
                          setCodingForm((prev) => ({
                            ...prev,
                            testCases: prev.testCases.map((item, i) =>
                              i === idx
                                ? { ...item, expectedOutput: val }
                                : item
                            ),
                          }))
                        }}
                      />
                    </div>
                    <div
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        fontSize: 12,
                      }}
                    >
                      <label
                        style={{
                          display: 'flex',
                          alignItems: 'center',
                          gap: 6,
                        }}
                      >
                        <input
                          type="checkbox"
                          checked={tc.hidden}
                          onChange={(e) => {
                            const checked = e.target.checked
                            setCodingForm((prev) => ({
                              ...prev,
                              testCases: prev.testCases.map((item, i) =>
                                i === idx ? { ...item, hidden: checked } : item
                              ),
                            }))
                          }}
                        />
                        Hidden test case
                      </label>
                      {codingForm.testCases.length > 1 && (
                        <button
                          type="button"
                          className="cc-btn cc-btn--outline"
                          style={{ padding: '2px 8px', fontSize: 11 }}
                          onClick={() =>
                            setCodingForm((prev) => ({
                              ...prev,
                              testCases: prev.testCases.filter(
                                (_, i) => i !== idx
                              ),
                            }))
                          }
                        >
                          Remove
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'flex-end',
                  gap: 10,
                  marginTop: 6,
                }}
              >
                <button
                  type="button"
                  className="cc-btn cc-btn--outline"
                  disabled={savingCoding}
                  onClick={() => setCodingModalOpen(false)}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="cc-btn cc-btn--navy"
                  disabled={savingCoding}
                >
                  {savingCoding
                    ? 'Saving...'
                    : editingCodingId
                      ? 'Save Changes'
                      : 'Create Coding Problem'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {careerModalOpen && (
        <div
          role="dialog"
          aria-modal="true"
          onClick={() => !savingCareer && setCareerModalOpen(false)}
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 1000,
            background: 'rgba(0, 0, 0, 0.72)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 24,
          }}
        >
          <div
            className="cc-card"
            onClick={(e) => e.stopPropagation()}
            style={{
              padding: 24,
              maxWidth: 520,
              width: '100%',
              display: 'grid',
              gap: 14,
            }}
          >
            <h3 style={{ fontSize: 18, fontWeight: 600 }}>
              Create Career Track
            </h3>
            {careerModalError && (
              <p className="error" role="alert">
                {careerModalError}
              </p>
            )}
            <form
              onSubmit={handleCreateCareer}
              style={{ display: 'grid', gap: 12 }}
            >
              <div>
                <label className="cc-label">Career Name</label>
                <input
                  type="text"
                  required
                  className="cc-input"
                  placeholder="e.g. AI / ML Engineer"
                  value={careerForm.name}
                  onChange={(e) =>
                    setCareerForm((prev) => ({ ...prev, name: e.target.value }))
                  }
                />
              </div>
              <div>
                <label className="cc-label">Career Type</label>
                <select
                  className="cc-input"
                  value={careerForm.careerType}
                  onChange={(e) =>
                    setCareerForm((prev) => ({
                      ...prev,
                      careerType: e.target.value,
                    }))
                  }
                >
                  <option value="TECH">TECH</option>
                  <option value="NON_TECH">NON_TECH</option>
                </select>
              </div>
              <div>
                <label className="cc-label">Description</label>
                <textarea
                  rows={2}
                  className="cc-input"
                  placeholder="Brief overview of this career track"
                  value={careerForm.description}
                  onChange={(e) =>
                    setCareerForm((prev) => ({
                      ...prev,
                      description: e.target.value,
                    }))
                  }
                />
              </div>
              <div>
                <label className="cc-label">Initial Technology Name</label>
                <input
                  type="text"
                  required
                  className="cc-input"
                  placeholder="e.g. PyTorch"
                  value={careerForm.initialTechnologyName}
                  onChange={(e) =>
                    setCareerForm((prev) => ({
                      ...prev,
                      initialTechnologyName: e.target.value,
                    }))
                  }
                />
              </div>
              <div>
                <label className="cc-label">
                  Initial Technology Description (Optional)
                </label>
                <input
                  type="text"
                  className="cc-input"
                  placeholder="e.g. Neural networks and model training"
                  value={careerForm.initialTechnologyDescription}
                  onChange={(e) =>
                    setCareerForm((prev) => ({
                      ...prev,
                      initialTechnologyDescription: e.target.value,
                    }))
                  }
                />
              </div>
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'flex-end',
                  gap: 10,
                  marginTop: 4,
                }}
              >
                <button
                  type="button"
                  className="cc-btn cc-btn--outline"
                  disabled={savingCareer}
                  onClick={() => setCareerModalOpen(false)}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="cc-btn cc-btn--navy"
                  disabled={savingCareer}
                >
                  {savingCareer ? 'Creating...' : 'Create Career Track'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {techModalCareer && (
        <div
          role="dialog"
          aria-modal="true"
          onClick={() => !savingTech && setTechModalCareer(null)}
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 1000,
            background: 'rgba(0, 0, 0, 0.72)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 24,
          }}
        >
          <div
            className="cc-card"
            onClick={(e) => e.stopPropagation()}
            style={{
              padding: 24,
              maxWidth: 480,
              width: '100%',
              display: 'grid',
              gap: 14,
            }}
          >
            <h3 style={{ fontSize: 18, fontWeight: 600 }}>
              Add Technology to {techModalCareer.name}
            </h3>
            {techModalError && (
              <p className="error" role="alert">
                {techModalError}
              </p>
            )}
            <form
              onSubmit={handleAddTechnology}
              style={{ display: 'grid', gap: 12 }}
            >
              <div>
                <label className="cc-label">Technology Name</label>
                <input
                  type="text"
                  required
                  className="cc-input"
                  placeholder="e.g. TypeScript"
                  value={techForm.name}
                  onChange={(e) =>
                    setTechForm((prev) => ({ ...prev, name: e.target.value }))
                  }
                />
              </div>
              <div>
                <label className="cc-label">Description (Optional)</label>
                <input
                  type="text"
                  className="cc-input"
                  placeholder="e.g. Static typing for JavaScript"
                  value={techForm.description}
                  onChange={(e) =>
                    setTechForm((prev) => ({
                      ...prev,
                      description: e.target.value,
                    }))
                  }
                />
              </div>
              <div>
                <label className="cc-label">
                  Default Topic Name (Optional)
                </label>
                <input
                  type="text"
                  className="cc-input"
                  placeholder="e.g. Generics & Type Narrowing"
                  value={techForm.defaultTopicName}
                  onChange={(e) =>
                    setTechForm((prev) => ({
                      ...prev,
                      defaultTopicName: e.target.value,
                    }))
                  }
                />
              </div>
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'flex-end',
                  gap: 10,
                  marginTop: 4,
                }}
              >
                <button
                  type="button"
                  className="cc-btn cc-btn--outline"
                  disabled={savingTech}
                  onClick={() => setTechModalCareer(null)}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="cc-btn cc-btn--navy"
                  disabled={savingTech}
                >
                  {savingTech ? 'Adding...' : 'Add Technology'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </PortalLayout>
  )
}
