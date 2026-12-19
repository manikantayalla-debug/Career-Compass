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

// One line per page: the URL on the left, the page to show on the right
export default function App() {
  return (
    <Routes>
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <Dashboard />
          </ProtectedRoute>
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
          <ProtectedRoute>
            <BaselineMcqAssessment />
          </ProtectedRoute>
        }
      />
      <Route
        path="/assessment/coding"
        element={
          <ProtectedRoute>
            <CodingAssessment />
          </ProtectedRoute>
        }
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
