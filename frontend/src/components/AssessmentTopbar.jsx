import { Link } from 'react-router-dom'
import compassIcon from '../assets/icons/compass.svg'

// Simple top header used on assessment pages (no sidebar so students stay focused)
export default function AssessmentTopbar() {
  return (
    <header className="assessment-topbar">
      <Link to="/dashboard" className="assessment-topbar-brand">
        <span className="portal-brand-mark">
          <img src={compassIcon} alt="" />
        </span>
        <span className="portal-brand-name">Career Compass</span>
      </Link>
      <span className="assessment-topbar-role">STUDENT PORTAL</span>
    </header>
  )
}
