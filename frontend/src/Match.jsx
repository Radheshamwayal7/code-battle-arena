import { useEffect, useMemo, useState } from 'react'
import { Client } from '@stomp/stompjs'
import App from './App.jsx'

const MATCH_MS = 10 * 60 * 1000

function socketUrl() {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    return `${protocol}//${window.location.host}/ws`
}

export default function Match({ room, me, playerToken, onLeave }) {
    const [now, setNow] = useState(Date.now())
    const [snapshot, setSnapshot] = useState(room)
    const [rival, setRival] = useState({ passed: 0, total: 0 })
    const [connection, setConnection] = useState('connecting')

    useEffect(() => setSnapshot(room), [room])

    useEffect(() => {
        const timer = setInterval(() => setNow(Date.now()), 250)
        return () => clearInterval(timer)
    }, [])

    useEffect(() => {
        const client = new Client({
            brokerURL: socketUrl(),
            reconnectDelay: 3000,
            heartbeatIncoming: 10000,
            heartbeatOutgoing: 10000,
            onConnect: async () => {
                setConnection('connected')
                client.subscribe(`/topic/rooms/${room.code}`, msg => setSnapshot(JSON.parse(msg.body)))
                client.subscribe(`/topic/rooms/${room.code}/progress`, msg => {
                    const progress = JSON.parse(msg.body)
                    if (progress.player !== me) setRival(progress)
                })
                const res = await fetch(`/api/rooms/${room.code}`)
                if (res.ok) setSnapshot(await res.json())
            },
            onWebSocketClose: () => setConnection('reconnecting'),
            onStompError: () => setConnection('reconnecting'),
        })
        client.activate()
        return () => { client.deactivate() }
    }, [room.code, me])

    const wait = snapshot.startsAt - now
    const left = snapshot.startsAt
        ? Math.max(0, Math.ceil((snapshot.startsAt + MATCH_MS - now) / 1000))
        : 600
    const clock = `${Math.floor(left / 60)}:${String(left % 60).padStart(2, '0')}`
    const over = Boolean(snapshot.winner)
    const rivalName = me === snapshot.host ? snapshot.guest : snapshot.host
    const title = useMemo(() => {
        if (snapshot.winner === 'DRAW') return 'DRAW'
        if (!snapshot.winner) return ''
        return snapshot.winner === me ? 'VICTORY' : 'DEFEAT'
    }, [snapshot.winner, me])

    if (wait > 0) {
        const seconds = Math.ceil(wait / 1000)
        return (
            <section className="panel" style={{ maxWidth: 520, margin: '15vh auto', textAlign: 'center' }}>
                <h2>{snapshot.host} vs {snapshot.guest}</h2>
                <p>Match starts in</p>
                <h1 style={{ fontSize: 88, margin: 12 }}>{seconds}</h1>
                <small>Keep this tab open. Reconnection is automatic.</small>
            </section>
        )
    }

    return (
        <>
            <div className="match-bar">
                <div><strong>{snapshot.host}</strong> <span>vs</span> <strong>{snapshot.guest}</strong></div>
                <div className={left <= 60 ? 'match-clock urgent' : 'match-clock'}>{clock}</div>
                <small className={connection === 'connected' ? 'connection-ok' : 'connection-warn'}>
                    {connection === 'connected' ? 'Live' : 'Reconnecting…'}
                </small>
            </div>
            <div className="rival-progress">
                <span>{rivalName}: {rival.total ? `${rival.passed}/${rival.total} tests` : 'Waiting for submission'}</span>
                {rival.total > 0 && <progress value={rival.passed} max={rival.total} />}
            </div>
            {title && <h1 className={title === 'VICTORY' ? 'match-result win' : 'match-result'}>{title}</h1>}
            {!over && left === 0 && <p className="match-result">Finalizing result…</p>}
            <App match={{
                code: snapshot.code,
                player: me,
                playerToken,
                problemId: snapshot.problemId,
                over: over || left === 0,
            }} />
            <div style={{ textAlign: 'center', padding: 16 }}>
                <button onClick={onLeave}>Leave match</button>
            </div>
        </>
    )
}
