import { useState, useEffect, useRef } from 'react'
import { Link } from 'react-router-dom'
import userIcon from '../assets/icons/user.svg'
import StatusBadge from './StatusBadge.jsx'

export default function PortalHeader({
  title,
  subtitle,
  rightType = 'badge',
  badgeLabel = 'STUDENT PORTAL',
  largeSubtitle = false,
  profile = {
    name: 'Student',
    email: 'student@careercompass.edu',
    career: 'Web Developer',
  },
}) {
  const [menuOpen, setMenuOpen] = useState(false)
  const menuRef = useRef(null)

  useEffect(() => {
    function handleOutsideClick(e) {
      if (menuRef.current && !menuRef.current.contains(e.target)) {
        setMenuOpen(false)
      }
    }
    if (menuOpen) {
      document.addEventListener('mousedown', handleOutsideClick)
    }
    return () => document.removeEventListener('mousedown', handleOutsideClick)
  }, [menuOpen])

  return (
    <header className="portal-header">
      <div>
        <h1 className="portal-title">{title}</h1>
        {subtitle && (
          <p className={`portal-subtitle${largeSubtitle ? ' portal-subtitle--lg' : ''}`}>
            {subtitle}
          </p>
        )}
      </div>

      {rightType === 'avatar' ? (
        <div className="portal-avatar-wrap" ref={menuRef}>
          <button
            type="button"
            className="portal-avatar-btn"
            title="Student profile"
            aria-label="Student profile"
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen((prev) => !prev)}
          >
            <img src={userIcon} alt="Profile" />
          </button>

          {menuOpen && (
            <div className="portal-profile-menu">
              <div className="portal-profile-info">
                <p className="portal-profile-name">{profile.name}</p>
                <p className="portal-profile-meta">{profile.email}</p>
                <p className="portal-profile-meta">Track: {profile.career}</p>
              </div>
              <Link
                to="/career-selection"
                className="portal-profile-link"
                onClick={() => setMenuOpen(false)}
              >
                My Career
              </Link>
              <Link
                to="/results"
                className="portal-profile-link"
                onClick={() => setMenuOpen(false)}
              >
                Results & Progress
              </Link>
              <Link
                to="/login"
                className="portal-profile-link portal-profile-link--danger"
                onClick={() => {
                  localStorage.removeItem('cc_token')
                  localStorage.removeItem('cc_user')
                  setMenuOpen(false)
                }}
              >
                Logout
              </Link>
            </div>
          )}
        </div>
      ) : rightType === 'badge' ? (
        <StatusBadge tone="blue">{badgeLabel}</StatusBadge>
      ) : null}
    </header>
  )
}
