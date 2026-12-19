import { Routes, Route } from 'react-router'

// Placeholder pages — full implementations arrive in Phase 9
function HomePage() {
  return (
    <main style={{ fontFamily: 'sans-serif', padding: '2rem' }}>
      <h1>Nexa Services</h1>
      <p>Welcome. Please log in to continue.</p>
    </main>
  )
}

function NotFoundPage() {
  return (
    <main style={{ fontFamily: 'sans-serif', padding: '2rem' }}>
      <h1>404 — Page not found</h1>
    </main>
  )
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
