import { Routes, Route, Navigate } from 'react-router-dom'
import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import Dashboard from './pages/Dashboard.jsx'
import CareerSelection from './pages/CareerSelection.jsx'
import BaselineMcqAssessment from './pages/BaselineMcqAssessment.jsx'
import CodingAssessment from './pages/CodingAssessment.jsx'

// One line per page: the URL on the left, the page to show on the right
export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/dashboard" element={<Dashboard />} />
      <Route path="/career-selection" element={<CareerSelection />} />
      <Route path="/assessment/mcq" element={<BaselineMcqAssessment />} />
      <Route path="/assessment/coding" element={<CodingAssessment />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
