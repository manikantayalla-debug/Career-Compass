import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import Dashboard from '../pages/Dashboard.jsx'
import SkillGap from '../pages/SkillGap.jsx'

describe('Dashboard & SkillGap Pages', () => {
  beforeEach(() => {
    localStorage.setItem('cc_token', 'jwt-token')
    localStorage.setItem(
      'cc_user',
      JSON.stringify({
        fullName: 'Riya Sharma',
        email: 'riya@imcc.edu',
        role: 'STUDENT',
      })
    )
    localStorage.setItem('cc_onboarding_complete', 'true')
  })

  it('renders live Dashboard stats and Stage 3/4 roadmap progress', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((url) => {
        if (url === '/api/careers/selection') {
          return Promise.resolve({
            ok: true,
            status: 200,
            json: () => Promise.resolve({ onboardingComplete: true }),
          })
        }
        if (url === '/api/dashboard') {
          return Promise.resolve({
            ok: true,
            status: 200,
            json: () =>
              Promise.resolve({
                studentName: 'Riya Sharma',
                email: 'riya@imcc.edu',
                careerName: 'Java Backend Developer',
                selectedTechnologies: ['Core Java', 'Spring Boot'],
                hasAssessment: true,
                assessmentStatus: 'SUBMITTED',
                mcqScore: 70,
                codingScore: 80,
                readinessScore: 75,
                readinessStatus: 'READY',
                skillsToImproveCount: 1,
                topGaps: [
                  {
                    gapId: 1,
                    topicName: 'REST Semantics',
                    technologyName: 'REST APIs',
                    performancePercentage: 45,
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
              hasRoadmap: true,
              roadmapCompleted: false,
              completionPercentage: 50,
              reassessmentAttempts: 0,
              eligible: false,
              hasInProgressReassessment: false,
            }),
        })
      })
    )

    render(
      <MemoryRouter>
        <Dashboard />
      </MemoryRouter>
    )

    expect(
      await screen.findByText('Java Backend Developer')
    ).toBeInTheDocument()
    expect(screen.getByText('75%')).toBeInTheDocument()
    expect(screen.getByText('In progress (50%)')).toBeInTheDocument()
  })

  it('renders live SkillGap topic cards with performance badges', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() =>
        Promise.resolve({
          ok: true,
          status: 200,
          json: () =>
            Promise.resolve({
              hasResults: true,
              careerName: 'Java Backend Developer',
              readinessScore: 68,
              readinessStatus: 'ALMOST_READY',
              weakCount: 1,
              averageCount: 0,
              strongCount: 1,
              gaps: [
                {
                  gapId: 11,
                  topicName: 'REST Semantics',
                  technologyName: 'REST APIs',
                  skillName: 'HTTP',
                  performancePercentage: 40,
                  performanceLevel: 'WEAK',
                  priorityLabel: 'High Priority',
                  targetPercentage: 80,
                },
              ],
            }),
        })
      )
    )

    render(
      <MemoryRouter>
        <SkillGap />
      </MemoryRouter>
    )

    expect(await screen.findByText('REST Semantics')).toBeInTheDocument()
    expect(screen.getByText('WEAK · High Priority')).toBeInTheDocument()
  })
})
