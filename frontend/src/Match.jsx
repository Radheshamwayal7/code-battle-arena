import { useEffect, useState } from 'react'
import App from './App.jsx'

const MATCH_MS = 10 * 60 * 1000

export default function Match({ room }) {
    const [now, setNow] = useState(Date.now())

    useEffect(() => {
        const timer = setInterval(() => setNow(Date.now()), 200)
        return () => clearInterval(timer)
    }, [])

    const wait = room.startsAt - now
    const big = { textAlign: 'center', fontSize: 96, marginTop: '25vh' }

    if (wait > 0) {
        const seconds = Math.ceil(wait / 1000)
        return <h1 style={big}>{seconds > 3 ? 'Get ready' : seconds}</h1>
    }

    const left = Math.max(0, Math.ceil((room.startsAt + MATCH_MS - now) / 1000))
    const clock = `${Math.floor(left / 60)}:${String(left % 60).padStart(2, '0')}`

    return (
        <>
            <h2 style={{ textAlign: 'center', color: left <= 60 ? '#f85149' : undefined }}>
                {room.host} ⚔️ {room.guest} · {left > 0 ? clock : "Time's up!"}
            </h2>
            {wait > -1000 && <h1 style={{ textAlign: 'center', color: '#f0b429' }}>FIGHT!</h1>}
            <App />
        </>
    )
}