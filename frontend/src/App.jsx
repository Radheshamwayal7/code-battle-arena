import { useEffect, useState } from 'react'
import Editor from '@monaco-editor/react'
import './App.css'

const starterCode = `import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        // write your code here
    }
}
`

export default function App({ match }) {
    const [problems, setProblems] = useState([])
    const [selected, setSelected] = useState(null)
    const [code, setCode] = useState(starterCode)
    const [input, setInput] = useState('')
    const [output, setOutput] = useState('')
    const [running, setRunning] = useState(false)
    const [error, setError] = useState('')

    useEffect(() => {
        fetch('/api/problems')
            .then(res => {
                if (!res.ok) throw new Error('Request failed')
                return res.json()
            })
            .then(data => {
                setProblems(data)
                setSelected(data.find(p => p.id === match?.problemId) || data[0])
            })
            .catch(() => setError('Could not load problems. Is the backend running?'))
    }, [match?.problemId])

    function choose(problem) {
        setSelected(problem)
        setCode(starterCode)
        setInput('')
        setOutput('')
    }

    async function runCode() {
        setRunning(true)
        setOutput('Running...')
        try {
            const res = await fetch('/api/run', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ code, input }),
            })
            if (!res.ok) throw new Error('Request failed')
            const result = await res.json()
            setOutput(result.output || '(no output)')
        } catch {
            setOutput('Could not run the code. Check the backend console.')
        }
        setRunning(false)
    }

    async function submitCode() {
        setRunning(true)
        setOutput('Judging...')
        try {
            const res = await fetch(match ? `/api/rooms/${match.code}/submit` : '/api/submit', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(match
                    ? { player: match.player, code }
                    : { problemId: selected.id, code }),
            })
            if (!res.ok) throw new Error('Request failed')
            const r = await res.json()
            setOutput(`${r.passed} of ${r.total} passed\n${r.message}`)
        } catch {
            setOutput('Could not submit. The match may be over, or check the backend console.')
        }
        setRunning(false)
    }

    return (
        <>
            <header>⚔️ Code Battle Arena</header>
            <main className="layout">
                <aside className="panel list">
                    {error && <p>{error}</p>}
                    {problems.filter(p => !match || p.id === match.problemId).map(p => (
                        <button key={p.id} disabled={running} onClick={() => choose(p)}
                                className={selected?.id === p.id ? 'active' : ''}>
                            {p.title}
                        </button>
                    ))}
                    {selected && (
                        <>
                            <h2>{selected.title}</h2>
                            <small>{selected.difficulty}</small>
                            <p>{selected.description}</p>
                        </>
                    )}
                </aside>

                {selected && (
                    <section className="panel">
                        <Editor key={selected.id} height="55vh" theme="vs-dark"
                                defaultLanguage="java" defaultValue={starterCode}
                                onChange={value => setCode(value || '')} />
                        <div className="actions">
                            <button onClick={runCode} disabled={running}>▶ Run</button>
                            <button className="submit" onClick={submitCode}
                                    disabled={running || match?.over}>Submit</button>
                        </div>
                        <textarea rows="2" placeholder="Input for Run, for example: 5 7"
                                  value={input} onChange={e => setInput(e.target.value)} />
                        <pre>{output || 'Output appears here'}</pre>
                    </section>
                )}
            </main>
        </>
    )
}