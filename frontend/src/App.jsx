import { useEffect, useState } from 'react'
import Editor from '@monaco-editor/react'
import { apiUrl } from './api.js'
import './App.css'

const starterCode = `import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        // write your solution here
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
        let active = true
        fetch(apiUrl('/api/problems'))
            .then(res => {
                if (!res.ok) throw new Error('Request failed')
                return res.json()
            })
            .then(data => {
                if (!active) return
                const problem = data.find(item => item.id === match?.problemId) || (!match ? data[0] : null)
                setProblems(data)
                setSelected(problem || null)
                if (match && !problem) setError('The problem for this match is no longer available.')
            })
            .catch(() => active && setError('Could not load problems. Check the backend connection.'))
        return () => { active = false }
    }, [match?.problemId])

    function choose(problem) {
        setSelected(problem)
        setCode(starterCode)
        setInput('')
        setOutput('')
    }

    async function runCode() {
        if (!code.trim()) return
        setRunning(true)
        setOutput('Running…')
        try {
            const res = await fetch(apiUrl('/api/run'), {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ code, input }),
            })
            const result = await res.json().catch(() => ({}))
            if (!res.ok) throw new Error(result.detail || result.message || 'Run request failed')
            setOutput(result.output || '(no output)')
        } catch (err) {
            setOutput(err.message || 'Could not run the code.')
        } finally {
            setRunning(false)
        }
    }

    async function submitCode() {
        if (!selected || !code.trim() || running || match?.over) return
        setRunning(true)
        setOutput('Judging submission…')
        try {
            const path = match ? `/api/rooms/${match.code}/submit` : '/api/submit'
            const res = await fetch(apiUrl(path), {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(match
                    ? { playerToken: match.playerToken, code }
                    : { problemId: selected.id, code }),
            })
            const result = await res.json().catch(() => ({}))
            if (!res.ok) throw new Error(result.detail || result.message || 'Submission was rejected')
            setOutput(`${result.passed} of ${result.total} tests passed\n${result.message}`)
        } catch (err) {
            setOutput(err.message || 'Could not submit your solution.')
        } finally {
            setRunning(false)
        }
    }

    return (
        <>
            <header>Code Battle Arena</header>
            <main className="layout">
                <aside className="panel list">
                    {error && <p role="alert" className="error-text">{error}</p>}
                    {problems.filter(problem => !match || problem.id === match.problemId).map(problem => (
                        <button key={problem.id} disabled={running} onClick={() => choose(problem)}
                            className={selected?.id === problem.id ? 'active' : ''}>
                            {problem.title}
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
                    <section className="panel editor-panel">
                        <Editor height="55vh" theme="vs-dark" language="java"
                            value={code} onChange={value => setCode(value ?? '')}
                            options={{
                                minimap: { enabled: false },
                                fontSize: 14,
                                automaticLayout: true,
                                scrollBeyondLastLine: false,
                                tabSize: 4,
                            }} />
                        <div className="actions">
                            <button onClick={runCode} disabled={running}>Run code</button>
                            <button className="submit" onClick={submitCode}
                                disabled={running || match?.over}>Submit solution</button>
                        </div>
                        <label className="input-label" htmlFor="program-input">Standard input (Run only)</label>
                        <textarea id="program-input" rows="2" placeholder="Enter program input"
                            value={input} onChange={event => setInput(event.target.value)} />
                        <pre aria-live="polite">{output || 'Program output and judge results appear here.'}</pre>
                    </section>
                )}
            </main>
        </>
    )
}
