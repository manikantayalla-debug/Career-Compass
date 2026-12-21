import { useState } from 'react'
import { NavLink, Link } from 'react-router-dom'
import '../styles/portal.css'

import compassIcon from '../assets/icons/compass.svg'
import dashboardIcon from '../assets/icons/dashboard.svg'
import dashboardActiveIcon from '../assets/icons/dashboard-active.svg'
import careerIcon from '../assets/icons/career.svg'
import careerActiveIcon from '../assets/icons/career-active.svg'
import assessmentIcon from '../assets/icons/assessment.svg'
import assessmentActiveIcon from '../assets/icons/assessment-active.svg'
import gapIcon from '../assets/icons/gap.svg'
import gapActiveIcon from '../assets/icons/gap-active.svg'
import roadmapIcon from '../assets/icons/roadmap.svg'
import roadmapActiveIcon from '../assets/icons/roadmap-active.svg'
import progressIcon from '../assets/icons/progress.svg'
import progressActiveIcon from '../assets/icons/progress-active.svg'
import logoutIcon from '../assets/icons/logout.svg'

const STUDENT_NAV = [
  {
    to: '/',
    label: 'Dashboard',
    icon: dashboardIcon,
    activeIcon: dashboardActiveIcon,
    end: true,
  },
  {
    to: '/career-selection',
    label: 'My Career',
    icon: careerIcon,
    activeIcon: careerActiveIcon,
  },
  {
    to: '/assessment/mcq',
    label: 'Skill Assessment',
    icon: assessmentIcon,
    activeIcon: assessmentActiveIcon,
  },
  {
    to: '/skill-gap',
    label: 'Skill Gap Analysis',
    icon: gapIcon,
    activeIcon: gapActiveIcon,
  },
  {
    to: '/learning',
    label: 'Learning & Practice',
    icon: roadmapIcon,
    activeIcon: roadmapActiveIcon,
  },
  {
    to: '/reassessment',
    label: 'Reassessment',
    icon: assessmentIcon,
    activeIcon: assessmentActiveIcon,
  },
  {
    to: '/results',
    label: 'Results & Progress',
    icon: progressIcon,
    activeIcon: progressActiveIcon,
  },
]

const ADMIN_NAV = [
  {
    to: '/admin',
    label: 'Dashboard',
    icon: dashboardIcon,
    activeIcon: dashboardActiveIcon,
    end: true,
  },
  {
    to: '/admin/content',
    label: 'Content Management',
    icon: roadmapIcon,
    activeIcon: roadmapActiveIcon,
  },
  {
    to: '/admin/reports',
    label: 'Student Reports',
    icon: gapIcon,
    activeIcon: gapActiveIcon,
  },
]

export default function PortalLayout({
  portal = 'student',
  variant = 'default',
  children,
}) {
  const [collapsed, setCollapsed] = useState(false)
  const [navNotice, setNavNotice] = useState('')
  const isAdmin = portal === 'admin'
  const onboardingLocked =
    !isAdmin && localStorage.getItem('cc_onboarding_complete') !== 'true'
  const navItems = isAdmin ? ADMIN_NAV : STUDENT_NAV
  const mainClass =
    variant === 'compact'
      ? 'portal-main portal-main--compact'
      : variant === 'spacious'
        ? 'portal-main portal-main--spacious'
        : 'portal-main'

  return (
    <div className="portal-shell">
      <aside className={`portal-sidebar${collapsed ? ' collapsed' : ''}`}>
        <div>
          <div className="portal-brand-row">
            <Link
              to={
                isAdmin
                  ? '/admin'
                  : onboardingLocked
                    ? '/career-selection'
                    : '/'
              }
              className="portal-brand"
              title="Career Compass"
              onClick={(e) => {
                if (onboardingLocked) {
                  e.preventDefault()
                  setNavNotice(
                    'Please complete your Career & Technology Selection first before accessing other pages.'
                  )
                }
              }}
            >
              <span className="portal-brand-mark">
                <img src={compassIcon} alt="" />
              </span>
              <span className="portal-brand-name">Career Compass</span>
            </Link>

            <button
              type="button"
              className="portal-sidebar-toggle"
              onClick={() => setCollapsed((prev) => !prev)}
              title={collapsed ? 'Maximize sidebar' : 'Minimize sidebar'}
              aria-label={collapsed ? 'Maximize sidebar' : 'Minimize sidebar'}
            >
              {collapsed ? '»' : '«'}
            </button>
          </div>

          <p className="portal-role-label">
            {isAdmin ? 'ADMIN PORTAL' : 'STUDENT PORTAL'}
          </p>

          <nav className="portal-nav">
            {navItems.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                title={collapsed ? item.label : undefined}
                onClick={(e) => {
                  if (onboardingLocked && item.to !== '/career-selection') {
                    e.preventDefault()
                    setNavNotice(
                      `Please complete your Career & Technology Selection first before opening ${item.label}.`
                    )
                  } else {
                    setNavNotice('')
                  }
                }}
                className={({ isActive }) =>
                  `portal-nav-item${isActive ? ' active' : ''}`
                }
              >
                {({ isActive }) => (
                  <>
                    <img
                      src={isActive ? item.activeIcon : item.icon}
                      alt=""
                      className="portal-nav-icon"
                    />
                    <span className="portal-nav-label">{item.label}</span>
                  </>
                )}
              </NavLink>
            ))}
          </nav>
        </div>

        <div className="portal-sidebar-footer">
          <div className="portal-sidebar-divider" />
          <Link
            to="/login"
            className="portal-logout-btn"
            title={collapsed ? 'Logout' : undefined}
            onClick={() => {
              localStorage.removeItem('cc_token')
              localStorage.removeItem('cc_user')
              localStorage.removeItem('cc_onboarding_complete')
            }}
          >
            <img src={logoutIcon} alt="" />
            <span className="portal-logout-label">Logout</span>
          </Link>
        </div>
      </aside>

      <main className={mainClass}>
        {navNotice && (
          <div
            className="cc-card"
            role="alert"
            style={{
              padding: '12px 16px',
              marginBottom: 16,
              borderColor: '#f59e0b',
              background: '#fffbeb',
              color: '#92400e',
              fontSize: 14,
              fontWeight: 500,
            }}
          >
            {navNotice}
          </div>
        )}
        {children}
      </main>
    </div>
  )
}
