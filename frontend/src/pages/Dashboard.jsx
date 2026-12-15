import { Link } from 'react-router-dom'

export default function Dashboard() {
  return (
    <main style={{ padding: 32 }}>
      <h1>Dashboard</h1>
      <p style={{ margin: '12px 0' }}>Build your next page here.</p>
      <Link to="/">Logout</Link>
    </main>
  )
}
