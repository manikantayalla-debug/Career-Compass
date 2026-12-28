import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import LearningPractice from '../pages/LearningPractice.jsx'
import Reassessment from '../pages/Reassessment.jsx'

vi.mock('@monaco-editor/react', () => ({
  default: ({ value, onChange }) => (
    <textarea
      aria-label="mock-editor"
      value={value}
      onChange={(e) => onChange(e.target.value)}
    />
  ),
}))

describe('LearningPractice & Reassessment Pages', () => {
  beforeEach(() => {
    localStorage.setItem('cc_token', 'jwt-token')
    localStorage.setItem(
      'cc_user',
      JSON.stringify({ fullName: 'Riya', email: 'riya@imcc.edu' })
    )
    localStorage.setItem('cc_onboarding_complete', 'true')
  })

  it('renders AI roadmap tasks and opens MCQ Drill modal', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((url) => {
        if (url === '/api/roadmap') {
          return Promise.resolve({
            ok: true,
            status: 200,
            json: () =>
              Promise.resolve({
                hasRoadmap: true,
                careerName: 'Java Backend',
                aiModelUsed: 'gemini-3.5-flash-lite',
                summary: 'Focus on REST APIs first.',
                totalTasks: 2,
                completedTasks: 0,
                completionPercentage: 0,
                topics: [
                  {
                    roadmapTopicId: 1,
                    topicName: 'REST Semantics',
                    skillName: 'HTTP',
                    technologyName: 'REST APIs',
                    sequenceOrder: 1,
                    priority: 'HIGH',
                    status: 'PENDING',
                    completedTasksCount: 0,
                    totalTasksCount: 2,
                    tasks: [
                      {
                        taskId: 10,
                        taskType: 'READING_RESOURCE',
                        title: 'Read HTTP Methods',
                        description: 'Study PUT vs POST.',
                        resourceUrl:
                          'https://developer.mozilla.org/en-US/docs/Web/HTTP/Methods',
                        completed: false,
                      },
                      {
                        taskId: 11,
                        taskType: 'MCQ_PRACTICE',
                        title: 'REST MCQ Drill',
                        description: '5 questions',
                        completed: false,
                      },
                    ],
                  },
                ],
              }),
          })
        }
        return Promise.resolve({
          ok: true,
          status: 200,
          json: () =>
            Promise.resolve({
              taskId: 11,
              topicName: 'REST Semantics',
              targetScorePercentage: 75,
              questions: [
                {
                  questionId: 99,
                  questionText: 'Which HTTP method is idempotent?',
                  options: [
                    { id: 'A', text: 'POST' },
                    { id: 'B', text: 'PUT' },
                  ],
                },
              ],
            }),
        })
      })
    )

    const user = userEvent.setup()
    render(
      <MemoryRouter>
        <LearningPractice />
      </MemoryRouter>
    )

    expect(
      await screen.findByText('Focus on REST APIs first.')
    ).toBeInTheDocument()
    expect(screen.getByText('Open Learning Resource ↗')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Start MCQ Drill' }))
    expect(
      await screen.findByText('MCQ Drill: REST Semantics')
    ).toBeInTheDocument()
    expect(
      screen.getByText(/Which HTTP method is idempotent\?/)
    ).toBeInTheDocument()
  })

  it('locks Reassessment when roadmap tasks are incomplete', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() =>
        Promise.resolve({
          ok: true,
          status: 200,
          json: () =>
            Promise.resolve({
              eligible: false,
              reason: 'Complete your personalized roadmap tasks (1/4 done).',
              careerName: 'Java Backend',
              hasBaselineCompleted: true,
              baselineScore: 60,
              targetScore: 85,
              hasRoadmap: true,
              roadmapCompleted: false,
              completedTasks: 1,
              totalTasks: 4,
              completionPercentage: 25,
              reassessmentAttempts: 0,
              hasInProgressReassessment: false,
            }),
        })
      )
    )

    render(
      <MemoryRouter>
        <Reassessment />
      </MemoryRouter>
    )

    expect(await screen.findByText('Reassessment Locked')).toBeInTheDocument()
    expect(
      screen.getAllByRole('button', { name: 'Locked Until Roadmap Complete' })
    ).toHaveLength(2)
  })
})
