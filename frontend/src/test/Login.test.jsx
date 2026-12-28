import { describe, it, expect, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import Login from '../pages/Login.jsx'

describe('Login Page', () => {
  it('shows error alert on failed login (401)', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() =>
        Promise.resolve({
          ok: false,
          status: 401,
          json: () => Promise.resolve({ message: 'Invalid email or password' }),
        })
      )
    )

    const user = userEvent.setup()
    render(
      <MemoryRouter>
        <Login />
      </MemoryRouter>
    )

    await user.type(screen.getByLabelText('Email Address'), 'alex@imcc.edu')
    await user.type(screen.getByLabelText('Password'), 'wrongpass')
    await user.click(screen.getByRole('button', { name: /login/i }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Invalid email or password'
    )
  })

  it('stores token and redirects ADMIN user to /admin', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(() =>
        Promise.resolve({
          ok: true,
          status: 200,
          json: () =>
            Promise.resolve({
              accessToken: 'admin-jwt',
              user: { fullName: 'Admin', role: 'ADMIN' },
            }),
        })
      )
    )

    const user = userEvent.setup()
    render(
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/admin" element={<div>Admin Portal Home</div>} />
        </Routes>
      </MemoryRouter>
    )

    await user.type(screen.getByLabelText('Email Address'), 'admin@imcc.edu')
    await user.type(screen.getByLabelText('Password'), 'secret123')
    await user.click(screen.getByRole('button', { name: /login/i }))

    await waitFor(() => {
      expect(screen.getByText('Admin Portal Home')).toBeInTheDocument()
    })
    expect(localStorage.getItem('cc_token')).toBe('admin-jwt')
  })
})
