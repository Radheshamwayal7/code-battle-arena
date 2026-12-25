import { useEffect, useState } from 'react'
import { Client } from '@stomp/stompjs'
import App from './App.jsx'

export default function Lobby() {
    const [name, setName] = useState('')
    const [code, setCode] = useState('')
    const [room, setRoom] = useState(null)
    const [error, setError] = useState('')

    const roomCode = room?.code
    const guest = room?.guest

    async function send(url) {
        setError('')
        try {
            const res = await fetch(url, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ name }),
            })
            if (!res.ok) throw new Error()
            setRoom(await res.json())
        } catch {
            setError('Could not enter. Check your name and room code.')
        }
    }

    useEffect(() => {
        if (!roomCode || guest) return
        const client = new Client({
            brokerURL: `ws://${window.location.host}/ws`,
            onConnect: async () => {
                client.subscribe(`/topic/rooms/${roomCode}`,
                    msg => setRoom(JSON.parse(msg.body)))
                // in case the rival joined while we were connecting
                const res = await fetch(`/api/rooms/${roomCode}`)
                if (res.ok) setRoom(await res.json())
            },
        })
        client.activate()
        return () => client.deactivate()
    }, [roomCode, guest])

    if (guest) {
        return (
            <>
                <h2 style={{ textAlign: 'center' }}>{room.host} ⚔️ {guest}</h2>
                <App />
            </>
        )
    }

    return (
        <div className="panel" style={{ maxWidth: 360, margin: '80px auto', textAlign: 'center' }}>
            <h1>⚔️ Code Battle Arena</h1>
            {room ? (
                <>
                    <p>Share this code:</p>
                    <h2>{roomCode}</h2>
                    <p>Waiting for your rival...</p>
                </>
            ) : (
                <>
                    <input placeholder="Your name" maxLength="20" value={name}
                           onChange={e => setName(e.target.value)} />
                    <p><button onClick={() => send('/api/rooms')}>Create Room</button></p>
                    <input placeholder="Room code" value={code}
                           onChange={e => setCode(e.target.value.trim())} />
                    <p><button disabled={!code} onClick={() => send(`/api/rooms/${code}/join`)}>Join Room</button></p>
                    {error && <p>{error}</p>}
                </>
            )}
        </div>
    )
}