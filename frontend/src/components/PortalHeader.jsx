import { useState, useEffect, useRef } from 'react'
import { Link } from 'react-router-dom'
import userIcon from '../assets/icons/user.svg'
import StatusBadge from './StatusBadge.jsx'

function readStoredUser() {
  try {
    return JSON.parse(localStorage.getItem('cc_user') || 'null')
  } catch {
    return null
  }
}

export default function PortalHeader({
  barTitle = 'Dashboard',
  title,
  subtitle,
  rightType = 'badge',
  badgeLabel = 'STUDENT PORTAL',
  largeSubtitle = false,
  profile,
}) {
  const storedUser = readStoredUser()
  const isAdmin = profile?.role === 'Admin' || storedUser?.role === 'ADMIN'
  const resolvedProfile = {
    name:
      profile?.name || storedUser?.fullName || (isAdmin ? 'Admin' : 'Student'),
    email: profile?.email || storedUser?.email || '',
    career: profile?.career || '',
    role: profile?.role || (isAdmin ? 'Admin' : 'Student'),
  }
  const [menuOpen, setMenuOpen] = useState(false)
  const [theme, setTheme] = useState(
    () => localStorage.getItem('cc-theme') || 'light'
  )
  const menuRef = useRef(null)

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme)
    localStorage.setItem('cc-theme', theme)
  }, [theme])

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

  function toggleTheme() {
    setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'))
  }

  return (
    <>
      <header className="portal-header">
        <span className="portal-topbar-title">{barTitle}</span>

        <div className="portal-header-actions">
          <button
            type="button"
            className="portal-icon-btn"
            onClick={toggleTheme}
            title={
              theme === 'dark'
                ? 'Switch to light theme'
                : 'Switch to dark theme'
            }
            aria-label={
              theme === 'dark'
                ? 'Switch to light theme'
                : 'Switch to dark theme'
            }
          >
            {theme === 'dark' ? (
              <svg
                width="18"
                height="18"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
                style={{ color: '#facc15' }}
              >
                <circle cx="12" cy="12" r="4" />
                <path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41" />
              </svg>
            ) : (
              <svg
                width="18"
                height="18"
                viewBox="0 0 24 24"
                fill="none"
                stroke="#1e2f65"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                <path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z" />
              </svg>
            )}
          </button>

          <span className="portal-header-divider" />

          {rightType === 'avatar' ? (
            <div className="portal-avatar-wrap" ref={menuRef}>
              <button
                type="button"
                className="portal-avatar-btn"
                title={isAdmin ? 'Admin profile' : 'Student profile'}
                aria-label={isAdmin ? 'Admin profile' : 'Student profile'}
                aria-expanded={menuOpen}
                onClick={() => setMenuOpen((prev) => !prev)}
              >
                <span className="portal-avatar-circle">
                  <img src={userIcon} alt="Profile" />
                </span>
                <span className="portal-avatar-meta">
                  <span className="portal-avatar-name">
                    {resolvedProfile.name}
                  </span>
                  <span className="portal-avatar-role">
                    {resolvedProfile.role}
                  </span>
                </span>
              </button>

              {menuOpen && (
                <div className="portal-profile-menu">
                  <div className="portal-profile-info">
                    <p className="portal-profile-name">
                      {resolvedProfile.name}
                    </p>
                    {resolvedProfile.email && (
                      <p className="portal-profile-meta">
                        {resolvedProfile.email}
                      </p>
                    )}
                    {!isAdmin && resolvedProfile.career && (
                      <p className="portal-profile-meta">
                        Track: {resolvedProfile.career}
                      </p>
                    )}
                  </div>
                  {isAdmin ? (
                    <>
                      <Link
                        to="/admin"
                        className="portal-profile-link"
                        onClick={() => setMenuOpen(false)}
                      >
                        Admin Dashboard
                      </Link>
                      <Link
                        to="/admin/content"
                        className="portal-profile-link"
                        onClick={() => setMenuOpen(false)}
                      >
                        Content Management
                      </Link>
                      <Link
                        to="/admin/reports"
                        className="portal-profile-link"
                        onClick={() => setMenuOpen(false)}
                      >
                        Student Reports
                      </Link>
                    </>
                  ) : (
                    <>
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
                    </>
                  )}
                  <Link
                    to="/login"
                    className="portal-profile-link portal-profile-link--danger"
                    onClick={() => {
                      localStorage.removeItem('cc_token')
                      localStorage.removeItem('cc_user')
                      localStorage.removeItem('cc_onboarding_complete')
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
        </div>
      </header>

      {title && (
        <div className="portal-intro">
          <h1 className="portal-title">{title}</h1>
          {subtitle && (
            <p
              className={`portal-subtitle${largeSubtitle ? ' portal-subtitle--lg' : ''}`}
            >
              {subtitle}
            </p>
          )}
        </div>
      )}
    </>
  )
}
