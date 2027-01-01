import { useEffect, useState } from 'react'
import { apiUrl } from './api.js'

export default function Leaderboard() {
    const [scores, setScores] = useState([])

    useEffect(() => {
        fetch(apiUrl('/api/leaderboard'))
            .then(res => (res.ok ? res.json() : []))
            .then(setScores)
            .catch(() => setScores([]))
    }, [])

    return (
        <>
            <h3>🏆 Leaderboard</h3>
            {scores.length === 0 && <p>No wins yet</p>}
            {scores.map((score, index) => (
                <p key={score.name}>{index + 1}. {score.name}: {score.wins} {score.wins === 1 ? 'win' : 'wins'}</p>
            ))}
        </>
    )
}
