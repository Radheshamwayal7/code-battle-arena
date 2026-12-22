import { useEffect, useState } from 'react'

export default function App() {
  const [problems, setProblems] = useState([])
  const [error, setError] = useState('')

  useEffect(() => {
    fetch('/api/problems')
        .then(res => {
          if (!res.ok) throw new Error('Request failed')
          return res.json()
        })
        .then(setProblems)
        .catch(() => setError('Could not load problems. Is the backend running?'))
  }, [])

  return (
      <main>
        <h1>Code Battle Arena</h1>
        {error && <p>{error}</p>}
        {problems.map(p => (
            <section key={p.id}>
              <h2>{p.title} ({p.difficulty})</h2>
              <p>{p.description}</p>
            </section>
        ))}
      </main>
  )
}