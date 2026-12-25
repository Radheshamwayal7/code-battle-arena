import { useEffect, useState } from 'react'
import Editor from '@monaco-editor/react'

const starterCode = `import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        // write your code here
    }
}
`

export default function App() {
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
                setSelected(data[0])
            })
            .catch(() => setError('Could not load problems. Is the backend running?'))
    }, [])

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
            const res = await fetch('/api/submit', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ problemId: selected.id, code }),
            })
            if (!res.ok) throw new Error('Request failed')
            const r = await res.json()
            setOutput(`${r.passed} of ${r.total} passed\n${r.message}`)
        } catch {
            setOutput('Could not submit. Check the backend console.')
        }
        setRunning(false)
    }

    return (
        <main>
            <h1>Code Battle Arena</h1>
            {error && <p>{error}</p>}

            {problems.map(p => (
                <button key={p.id} disabled={running} onClick={() => choose(p)}>
                    {p.title}
                </button>
            ))}

            {selected && (
                <>
                    <h2>{selected.title} ({selected.difficulty})</h2>
                    <p>{selected.description}</p>
                    <Editor
                        key={selected.id}
                        height="350px"
                        theme="vs-dark"
                        defaultLanguage="java"
                        defaultValue={starterCode}
                        onChange={value => setCode(value || '')}
                    />
                    <textarea
                        rows="3"
                        placeholder="Input, for example: 5 7"
                        value={input}
                        onChange={e => setInput(e.target.value)}
                    />
                    <br />
                    <button onClick={runCode} disabled={running}>
                        {running ? 'Running...' : 'Run'}
                    </button>
                    <button onClick={submitCode} disabled={running}>
                        Submit
                    </button>
                    <pre style={{ textAlign: 'left' }}>{output}</pre>
                </>
            )}
        </main>
    )
}