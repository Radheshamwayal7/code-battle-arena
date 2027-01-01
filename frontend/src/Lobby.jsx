import { useEffect, useState } from 'react'
import { Client } from '@stomp/stompjs'
import Match from './Match.jsx'
import Leaderboard from './Leaderboard.jsx'
import { apiUrl, websocketUrl } from './api.js'

const SESSION_KEY = 'code-battle-arena-seat'

export default function Lobby() {
    const [name, setName] = useState('')
    const [code, setCode] = useState('')
    const [session, setSession] = useState(() => {
        try {
            return JSON.parse(sessionStorage.getItem(SESSION_KEY) || 'null')
        } catch {
            return null
        }
    })
    const [room, setRoom] = useState(null)
    const [error, setError] = useState('')
    const [busy, setBusy] = useState(false)

    useEffect(() => {
        if (!session?.code || !session?.playerToken) return undefined
        let active = true
        fetch(apiUrl(`/api/rooms/${session.code}`))
            .then(res => {
                if (!res.ok) throw new Error('Room not found')
                return res.json()
            })
            .then(snapshot => {
                if (active) setRoom({ ...snapshot, player: session.player, playerToken: session.playerToken })
            })
            .catch(() => {
                if (!active) return
                sessionStorage.removeItem(SESSION_KEY)
                setSession(null)
                setError('Your previous room is no longer available. Create or join another room.')
            })
        return () => { active = false }
    }, [session?.code, session?.playerToken, session?.player])

    const roomCode = room?.code
    const guest = room?.guest

    useEffect(() => {
        if (!roomCode || !session?.playerToken) return undefined
        const client = new Client({
            brokerURL: websocketUrl(),
            reconnectDelay: 3000,
            heartbeatIncoming: 10000,
            heartbeatOutgoing: 10000,
            onConnect: async () => {
                client.subscribe(`/topic/rooms/${roomCode}`, message => {
                    const snapshot = JSON.parse(message.body)
                    setRoom(current => current
                        ? { ...snapshot, player: current.player, playerToken: current.playerToken }
                        : current)
                })
                const res = await fetch(apiUrl(`/api/rooms/${roomCode}`))
                if (res.ok) {
                    const snapshot = await res.json()
                    setRoom(current => current
                        ? { ...snapshot, player: current.player, playerToken: current.playerToken }
                        : current)
                }
            },
            onStompError: () => setError('Live connection issue. Reconnecting…'),
            onWebSocketClose: () => setError('Connection lost. Reconnecting…'),
        })
        client.activate()
        return () => { client.deactivate() }
    }, [roomCode, session?.playerToken])

    async function enter(path) {
        if (!name.trim()) {
            setError('Enter your display name first.')
            return
        }
        setBusy(true)
        setError('')
        try {
            const res = await fetch(apiUrl(path), {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ name: name.trim() }),
            })
            const data = await res.json().catch(() => ({}))
            if (!res.ok) throw new Error(data.detail || data.message || 'Could not enter this room.')
            const nextSession = { code: data.code, player: data.player, playerToken: data.playerToken }
            sessionStorage.setItem(SESSION_KEY, JSON.stringify(nextSession))
            setSession(nextSession)
            setRoom(data)
        } catch (err) {
            setError(err.message || 'Could not enter. Check your name and room code.')
        } finally {
            setBusy(false)
        }
    }

    function leaveRoom() {
        sessionStorage.removeItem(SESSION_KEY)
        setSession(null)
        setRoom(null)
        setName('')
        setCode('')
        setError('')
    }

    if (room?.guest) {
        return <Match room={room} me={session.player} playerToken={session.playerToken} onLeave={leaveRoom} />
    }

    return (
        <div className="panel" style={{ maxWidth: 400, margin: '64px auto', textAlign: 'center' }}>
            <h1>Code Battle Arena</h1>
            {room ? (
                <>
                    <p>Share this room code with your opponent.</p>
                    <h2 style={{ letterSpacing: 6 }}>{room.code}</h2>
                    <p>Waiting for a second player…</p>
                    <button onClick={leaveRoom}>Cancel room</button>
                </>
            ) : (
                <>
                    <input placeholder="Your display name" maxLength="20" value={name}
                        onChange={event => setName(event.target.value)} />
                    <p><button disabled={busy || !name.trim()} onClick={() => enter('/api/rooms')}>Create 1v1 room</button></p>
                    <input placeholder="Room code" maxLength="6" value={code}
                        onChange={event => setCode(event.target.value.toUpperCase().replace(/[^A-Z0-9_-]/g, ''))} />
                    <p><button disabled={busy || !name.trim() || code.length !== 6}
                        onClick={() => enter(`/api/rooms/${code}/join`)}>Join room</button></p>
                    <Leaderboard />
                </>
            )}
            {error && <p role="status" style={{ color: '#f85149' }}>{error}</p>}
        </div>
    )
}
