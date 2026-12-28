import { useEffect, useState } from 'react'

export default function Leaderboard() {
    const [scores, setScores] = useState([])

    useEffect(() => {
        fetch('/api/leaderboard')
            .then(res => (res.ok ? res.json() : []))
            .then(setScores)
            .catch(() => setScores([]))
    }, [])

    return (
        <>
            <h3>🏆 Leaderboard</h3>
            {scores.length === 0 && <p>No wins yet</p>}
            {scores.map((s, i) => (
                <p key={s.name}>{i + 1}. {s.name}: {s.wins} {s.wins === 1 ? 'win' : 'wins'}</p>
            ))}
        </>
    )
}