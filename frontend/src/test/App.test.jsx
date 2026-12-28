import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import App from '../App.jsx'

describe('App Route Guards', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'fetch',
      vi.fn((url) => {
        if (url === '/api/careers') {
          return Promise.resolve({
            ok: true,
            status: 200,
            json: () => Promise.resolve([]),
          })
        }
        if (url === '/api/careers/selection') {
          return Promise.resolve({
            ok: true,
            status: 200,
            json: () =>
              Promise.resolve({
                onboardingComplete:
                  localStorage.getItem('cc_onboarding_complete') === 'true',
              }),
          })
        }
        return Promise.resolve({
          ok: true,
          status: 200,
          json: () => Promise.resolve({}),
        })
      })
    )
  })

  it('redirects unauthenticated user from / to /login', async () => {
    render(
      <MemoryRouter initialEntries={['/']}>
        <App />
      </MemoryRouter>
    )
    expect(await screen.findByText('Welcome Back!')).toBeInTheDocument()
  })

  it('redirects student without onboarding from / to /career-selection', async () => {
    localStorage.setItem('cc_token', 'jwt-token')
    localStorage.setItem(
      'cc_user',
      JSON.stringify({ fullName: 'Aarav', role: 'STUDENT' })
    )
    localStorage.setItem('cc_onboarding_complete', 'false')

    render(
      <MemoryRouter initialEntries={['/']}>
        <App />
      </MemoryRouter>
    )
    expect(
      await screen.findByText('Career & Technology Selection')
    ).toBeInTheDocument()
  })

  it('blocks student from /admin and redirects to Dashboard', async () => {
    localStorage.setItem('cc_token', 'jwt-token')
    localStorage.setItem(
      'cc_user',
      JSON.stringify({ fullName: 'Aarav', role: 'STUDENT' })
    )
    localStorage.setItem('cc_onboarding_complete', 'true')

    render(
      <MemoryRouter initialEntries={['/admin']}>
        <App />
      </MemoryRouter>
    )
    expect(await screen.findByText(/Welcome back, Aarav!/)).toBeInTheDocument()
  })
})
