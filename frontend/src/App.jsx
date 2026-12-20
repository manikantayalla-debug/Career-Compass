import { Routes, Route, Navigate } from 'react-router-dom'
import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import Dashboard from './pages/Dashboard.jsx'
import CareerSelection from './pages/CareerSelection.jsx'
import BaselineMcqAssessment from './pages/BaselineMcqAssessment.jsx'
import CodingAssessment from './pages/CodingAssessment.jsx'

function ProtectedRoute({ children }) {
  const token = localStorage.getItem('cc_token')
  return token ? children : <Navigate to="/login" replace />
}

function RequireOnboarding({ children }) {
  const token = localStorage.getItem('cc_token')
  if (!token) {
    return <Navigate to="/login" replace />
  }
  const onboardingComplete =
    localStorage.getItem('cc_onboarding_complete') === 'true'
  if (!onboardingComplete) {
    return (
      <Navigate
        to="/career-selection"
        replace
        state={{
          onboardingNotice:
            'Please complete your Career & Technology Selection first before accessing other pages.',
        }}
      />
    )
  }
  return children
}

// One line per page: the URL on the left, the page to show on the right
export default function App() {
  return (
    <Routes>
      <Route
        path="/"
        element={
          <RequireOnboarding>
            <Dashboard />
          </RequireOnboarding>
        }
      />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/dashboard" element={<Navigate to="/" replace />} />
      <Route
        path="/career-selection"
        element={
          <ProtectedRoute>
            <CareerSelection />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assessment/mcq"
        element={
          <RequireOnboarding>
            <BaselineMcqAssessment />
          </RequireOnboarding>
        }
      />
      <Route
        path="/assessment/coding"
        element={
          <RequireOnboarding>
            <CodingAssessment />
          </RequireOnboarding>
        }
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
