import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import AssessmentTopbar from '../components/AssessmentTopbar.jsx'
import StatusBadge from '../components/StatusBadge.jsx'
import { baselineMcqData } from '../data/mockData.js'

export default function BaselineMcqAssessment({ data = baselineMcqData }) {
  const navigate = useNavigate()

  // currentQuestionIndex starts at 0 (Question 1)
  const [currentIndex, setCurrentIndex] = useState(0)
  // answers stores { questionNumber: selectedOptionText }
  const [answers, setAnswers] = useState({})

  const totalQuestions = data.totalQuestions || data.questions.length
  const questionNumber = currentIndex + 1
  const currentQuestion = data.questions[currentIndex % data.questions.length]
  const answeredCount = Object.keys(answers).length

  function handleSelectOption(optionText) {
    setAnswers({
      ...answers,
      [questionNumber]: optionText,
    })
  }

  function handlePrevious() {
    if (currentIndex > 0) {
      setCurrentIndex(currentIndex - 1)
    }
  }

  function handleNext() {
    if (questionNumber < totalQuestions) {
      setCurrentIndex(currentIndex + 1)
    } else {
      handleSubmit()
    }
  }

  // Later, send `answers` to your Spring Boot backend before navigating
  function handleSubmit() {
    navigate('/assessment/coding')
  }

  return (
    <div className="assessment-shell">
      <AssessmentTopbar />

      <div className="assessment-body">
        {/* Top title and countdown box */}
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 16,
          }}
        >
          <div>
            <h1 className="portal-title">{data.title}</h1>
            <p className="portal-subtitle portal-subtitle--lg">
              {data.subtitle}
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
              {data.timeRemaining}
            </span>
          </div>
        </div>

        {/* Left: Question card | Right: Question number navigation */}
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
              <StatusBadge tone="blue">{currentQuestion.category}</StatusBadge>
            </div>

            <h2 className="mcq-question-text">{currentQuestion.question}</h2>
            <p className="mcq-helper">Select one answer.</p>

            <div className="mcq-options">
              {currentQuestion.options.map((optionText) => {
                const isSelected = answers[questionNumber] === optionText
                return (
                  <button
                    key={optionText}
                    type="button"
                    className={`mcq-option${isSelected ? ' selected' : ''}`}
                    onClick={() => handleSelectOption(optionText)}
                  >
                    <span className="mcq-radio" />
                    <span>{optionText}</span>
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
                onClick={handleNext}
                className="cc-btn cc-btn--navy cc-btn--lg"
                style={{ width: 116 }}
              >
                {questionNumber < totalQuestions ? 'Next' : 'Finish'}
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
              {Array.from({ length: totalQuestions }, (_, index) => {
                const num = index + 1
                const isCurrent = num === questionNumber
                const isAnswered = Boolean(answers[num])

                let buttonClass = 'mcq-nav-num'
                if (isCurrent) buttonClass += ' current'
                else if (isAnswered) buttonClass += ' answered'

                return (
                  <button
                    key={num}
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
              onClick={handleSubmit}
              className="cc-btn cc-btn--navy cc-btn--lg cc-btn--full"
            >
              Submit Assessment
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
          <span style={{ fontWeight: 500 }}>{data.durationLabel}</span>
        </footer>
      </div>
    </div>
  )
}
