import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import AuthLayout from '../components/AuthLayout.jsx'
import { Arrow, Eye } from '../components/Icons.jsx'
import { getApiErrorMessage, isValidEmail } from '../utils/validation.js'

export default function Login() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    const trimmedEmail = email.trim()
    if (!isValidEmail(trimmedEmail)) {
      setError('Please enter a valid email address (e.g. name@example.com)')
      return
    }
    setLoading(true)
    try {
      const res = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: trimmedEmail, password }),
      })
      const data = await res.json().catch(() => ({}))
      if (!res.ok) {
        setError(getApiErrorMessage(data, 'Invalid email or password'))
        return
      }
      localStorage.setItem('cc_token', data.accessToken)
      localStorage.setItem('cc_user', JSON.stringify(data.user))

      if (data.user?.role === 'ADMIN') {
        navigate('/admin')
        return
      }

      const selectionRes = await fetch('/api/careers/selection', {
        headers: { Authorization: `Bearer ${data.accessToken}` },
      })
      if (selectionRes.ok) {
        const selection = await selectionRes.json().catch(() => ({}))
        localStorage.setItem(
          'cc_onboarding_complete',
          String(Boolean(selection.onboardingComplete))
        )
        if (!selection.onboardingComplete) {
          navigate('/career-selection')
          return
        }
      }
      navigate('/')
    } catch {
      setError('Unable to reach server. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout
      title={
        <>
          Your Skills.
          <br />
          Your Path. <span>Your Future.</span>
        </>
      }
      intro="Discover your strengths, identify skill gaps and follow a personalized learning path to become career-ready."
    >
      <form className="card" onSubmit={submit}>
        <span className="badge">Welcome</span>
        <h2>Welcome Back!</h2>
        <p className="sub">Login to continue your learning journey.</p>

        <label htmlFor="email">Email Address</label>
        <div className="field">
          <input
            id="email"
            type="email"
            autoComplete="email"
            placeholder="you@example.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
        </div>

        <label htmlFor="password">Password</label>
        <div className="field">
          <input
            id="password"
            type={showPassword ? 'text' : 'password'}
            autoComplete="current-password"
            placeholder="Enter your password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
          <button
            type="button"
            className="eye"
            aria-label="Show or hide password"
            onClick={() => setShowPassword(!showPassword)}
          >
            <Eye />
          </button>
        </div>

        <div className="row">
          <label className="remember">
            <input type="checkbox" /> Remember me
          </label>
        </div>

        {error && (
          <p className="error" role="alert">
            {error}
          </p>
        )}

        <button type="submit" className="submit" disabled={loading}>
          {loading ? 'Logging in...' : 'Login'} <Arrow />
        </button>
        <p className="switch">
          Don&apos;t have an account? <Link to="/register">Register here</Link>
        </p>
      </form>
    </AuthLayout>
  )
}
