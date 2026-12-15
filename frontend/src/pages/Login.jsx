import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import AuthLayout from '../components/AuthLayout.jsx'
import { Arrow, Eye } from '../components/Icons.jsx'

export default function Login() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)

  const submit = (e) => {
    e.preventDefault()
    // TODO: check email and password with your backend
    navigate('/dashboard')
  }

  return (
    <AuthLayout
      title={<>Your Skills.<br />Your Path. <span>Your Future.</span></>}
      intro="Discover your strengths, identify skill gaps and follow a personalized learning path to become career-ready."
    >
      <form className="card" onSubmit={submit}>
        <span className="badge">Welcome</span>
        <h2>Welcome Back!</h2>
        <p className="sub">Login to continue your learning journey.</p>

        <label htmlFor="email">Email Address</label>
        <div className="field">
          <input id="email" type="email" autoComplete="email" placeholder="you@example.com"
            value={email} onChange={(e) => setEmail(e.target.value)} required />
        </div>

        <label htmlFor="password">Password</label>
        <div className="field">
          <input id="password" type={showPassword ? 'text' : 'password'} autoComplete="current-password"
            placeholder="Enter your password" value={password}
            onChange={(e) => setPassword(e.target.value)} required />
          <button type="button" className="eye" aria-label="Show or hide password"
            onClick={() => setShowPassword(!showPassword)}>
            <Eye />
          </button>
        </div>

        <div className="row">
          <label className="remember">
            <input type="checkbox" /> Remember me
          </label>
        </div>

        <button type="submit" className="submit">Login <Arrow /></button>
        <p className="switch">Don't have an account? <Link to="/register">Register here</Link></p>
      </form>
    </AuthLayout>
  )
}
