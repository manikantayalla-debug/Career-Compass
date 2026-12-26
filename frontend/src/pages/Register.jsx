import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import AuthLayout from '../components/AuthLayout.jsx'
import { Arrow, Eye } from '../components/Icons.jsx'
import {
  PASSWORD_ERROR_MESSAGE,
  getApiErrorMessage,
  isStrongPassword,
  isValidEmail,
} from '../utils/validation.js'

export default function Register() {
  const navigate = useNavigate()
  const [form, setForm] = useState({
    name: '',
    email: '',
    password: '',
    confirm: '',
  })
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  // runs every time you type in any box
  const update = (e) => {
    const { id, value } = e.target
    if (id === 'name') {
      const cleaned = value.replace(/[^A-Za-z ]/g, '')
      setForm({ ...form, name: cleaned })
      if (cleaned !== value) {
        setError('Full name can only contain alphabetic letters and spaces')
      } else {
        setError('')
      }
      return
    }
    setForm({ ...form, [id]: value })
    setError('')
  }

  // runs when you press Register
  const submit = async (e) => {
    e.preventDefault()
    const trimmedName = form.name.trim()
    const trimmedEmail = form.email.trim()
    if (!/^[A-Za-z]+(?:\s+[A-Za-z]+)*$/.test(trimmedName)) {
      setError(
        'Full name must contain only alphabetic letters (no numbers or special characters)'
      )
      return
    }
    if (!isValidEmail(trimmedEmail)) {
      setError('Please enter a valid email address (e.g. name@example.com)')
      return
    }
    if (!isStrongPassword(form.password)) {
      setError(PASSWORD_ERROR_MESSAGE)
      return
    }
    if (form.password !== form.confirm) {
      setError('Passwords do not match')
      return
    }
    setLoading(true)
    try {
      const res = await fetch('/api/auth/register', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          fullName: trimmedName,
          email: trimmedEmail,
          password: form.password,
        }),
      })
      const data = await res.json().catch(() => ({}))
      if (!res.ok) {
        setError(getApiErrorMessage(data, 'Registration failed'))
        return
      }
      localStorage.setItem('cc_token', data.accessToken)
      localStorage.setItem('cc_user', JSON.stringify(data.user))
      localStorage.setItem('cc_onboarding_complete', 'false')
      navigate('/career-selection')
    } catch {
      setError('Unable to reach server. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  const passwordType = showPassword ? 'text' : 'password'
  const eyeButton = (
    <button
      type="button"
      className="eye"
      aria-label="Show or hide password"
      onClick={() => setShowPassword(!showPassword)}
    >
      <Eye />
    </button>
  )

  return (
    <AuthLayout
      title={
        <>
          Start your journey towards
          <br />a <span>career-ready future.</span>
        </>
      }
    >
      <form className="card" onSubmit={submit}>
        <span className="badge">Get Started</span>
        <h2>Create Your Account</h2>
        <p className="sub">Join Career Compass and begin your journey.</p>

        <label htmlFor="name">Full Name</label>
        <div className="field">
          <input
            id="name"
            placeholder="Enter your full name"
            value={form.name}
            onChange={update}
            required
          />
        </div>

        <label htmlFor="email">Email Address</label>
        <div className="field">
          <input
            id="email"
            type="email"
            placeholder="you@example.com"
            value={form.email}
            onChange={update}
            required
          />
        </div>

        <label htmlFor="password">Password</label>
        <div className="field">
          <input
            id="password"
            type={passwordType}
            placeholder="Create a password"
            value={form.password}
            onChange={update}
            required
          />
          {eyeButton}
        </div>

        <label htmlFor="confirm">Confirm Password</label>
        <div className="field">
          <input
            id="confirm"
            type={passwordType}
            placeholder="Confirm your password"
            value={form.confirm}
            onChange={update}
            required
          />
          {eyeButton}
        </div>

        {error && (
          <p className="error" role="alert">
            {error}
          </p>
        )}

        <button type="submit" className="submit" disabled={loading}>
          {loading ? 'Registering...' : 'Register'} <Arrow />
        </button>
        <p className="switch">
          Already have an account? <Link to="/login">Login</Link>
        </p>
      </form>
    </AuthLayout>
  )
}
