import { useEffect, useState } from 'react'
import { Client } from '@stomp/stompjs'
import App from './App.jsx'

const MATCH_MS = 10 * 60 * 1000

export default function Match({ room, me }) {
    const [now, setNow] = useState(Date.now())
    const [winner, setWinner] = useState(null)
    const [rival, setRival] = useState({ passed: 0, total: 3 })

    useEffect(() => {
        const timer = setInterval(() => setNow(Date.now()), 200)
        return () => clearInterval(timer)
    }, [])

    useEffect(() => {
        const client = new Client({
            brokerURL: `ws://${window.location.host}/ws`,
            onConnect: () => {
                client.subscribe(`/topic/rooms/${room.code}`,
                    msg => setWinner(JSON.parse(msg.body).winner))
                client.subscribe(`/topic/rooms/${room.code}/progress`, msg => {
                    const p = JSON.parse(msg.body)
                    if (p.player !== me) setRival(p)
                })
            },
        })
        client.activate()
        return () => client.deactivate()
    }, [room.code, me])

    const wait = room.startsAt - now
    const big = { textAlign: 'center', fontSize: 96, marginTop: '25vh' }

    if (wait > 0) {
        const seconds = Math.ceil(wait / 1000)
        return <h1 style={big}>{seconds > 3 ? 'Get ready' : seconds}</h1>
    }

    const left = Math.max(0, Math.ceil((room.startsAt + MATCH_MS - now) / 1000))
    const clock = `${Math.floor(left / 60)}:${String(left % 60).padStart(2, '0')}`
    const over = Boolean(winner) || left === 0
    const rivalName = me === room.host ? room.guest : room.host

    return (
        <>
            <h2 style={{ textAlign: 'center', color: left <= 60 ? '#f85149' : undefined }}>
                {room.host} ⚔️ {room.guest} · {clock}
            </h2>
            <p style={{ textAlign: 'center' }}>
                {rivalName}: {rival.passed} of {rival.total} tests{' '}
                <progress value={rival.passed} max={rival.total} />
            </p>
            {wait > -1000 && <h1 style={{ textAlign: 'center', color: '#f0b429' }}>FIGHT!</h1>}
            {over && (
                <h1 style={{ textAlign: 'center', fontSize: 64,
                    color: winner === me ? '#3fb950' : '#f85149' }}>
                    {!winner ? "TIME'S UP" : winner === me ? '🏆 VICTORY' : '💀 DEFEAT'}
                </h1>
            )}
            <App match={{ code: room.code, player: me, problemId: room.problemId, over }} />
        </>
    )
}