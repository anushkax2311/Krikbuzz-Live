import { useEffect, useRef, useState, type FormEvent } from 'react'
import { api, describeError } from '../lib/api'
import { speak, useVoice } from '../hooks/useVoice'
import { useToasts } from '../stores/toast'

interface Turn { id: number; role: 'you' | 'companion'; text: string }
const SUGGESTIONS = ['Who is the top scorer?', 'What is the score?', 'Who is the best bowler?', 'What is the run rate?', 'How many sixes so far?']

export default function Companion() {
  const [turns, setTurns] = useState<Turn[]>([])
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const push = useToasts((s) => s.push)
  const end = useRef<HTMLLIElement>(null)
  useEffect(() => { end.current?.scrollIntoView({ block: 'end' }) }, [turns.length, busy])

  async function ask(question: string, aloud = false) {
    const q = question.trim()
    if (!q || busy) return
    setBusy(true); setText('')
    setTurns((t) => [...t, { id: Date.now(), role: 'you', text: q }])
    try {
      const answer = await api.ask('demo', q)
      setTurns((t) => [...t, { id: Date.now() + 1, role: 'companion', text: answer }])
      if (aloud) speak(answer)
    } catch (error) {
      push('error', describeError(error))
    } finally { setBusy(false) }
  }
  const voice = useVoice((q) => void ask(q, true), (m) => push('error', m))
  const submit = (e: FormEvent) => { e.preventDefault(); void ask(text) }

  return (
    <main className="mx-auto flex max-w-3xl flex-col gap-4 px-4 py-8">
      <div>
        <h1 className="font-display text-4xl font-bold">Ask the match</h1>
        <p className="mt-1 text-chalk/80">Answers come straight from the stored scorecard. If the data cannot answer, it says so instead of guessing.</p>
      </div>
      <section aria-label="Conversation" className="rounded-3xl border border-line bg-turf">
        <ol className="h-[24rem] space-y-4 overflow-y-auto p-5" aria-live="polite">
          {turns.length === 0 && (
            <li>
              <p className="mb-3 text-mute">Try one of these:</p>
              <div className="flex flex-wrap gap-2">
                {SUGGESTIONS.map((s) => <button key={s} onClick={() => void ask(s)} className="rounded-full border border-line px-4 py-2 text-sm hover:border-lime">{s}</button>)}
              </div>
            </li>
          )}
          {turns.map((t) => (
            <li key={t.id} className={t.role === 'you' ? 'text-right' : ''}>
              <p className={`inline-block max-w-[85%] rounded-2xl px-4 py-2 text-left ${t.role === 'you' ? 'bg-lime text-pitch' : 'border border-line'}`}>{t.text}</p>
            </li>
          ))}
          {busy && <li className="text-mute" role="status">Checking the scorecard…</li>}
          <li ref={end} aria-hidden />
        </ol>
      </section>
      <form onSubmit={submit} className="flex gap-3">
        <label htmlFor="q" className="sr-only">Your question</label>
        <input id="q" value={text} onChange={(e) => setText(e.target.value)} maxLength={300} placeholder="Who is the top scorer?"
          className="min-w-0 flex-1 rounded-full border border-line bg-turf px-5 py-3 placeholder:text-mute" />
        {voice.supported && (
          <button type="button" onClick={voice.listen} disabled={busy} aria-pressed={voice.listening}
            className="rounded-full border border-line px-4 py-3 text-sm hover:border-lime disabled:opacity-50">
            {voice.listening ? 'Listening…' : 'Speak'}
          </button>
        )}
        <button disabled={busy || !text.trim()} className="rounded-full bg-lime px-6 py-3 font-semibold text-pitch disabled:opacity-50">Ask</button>
      </form>
    </main>
  )
}
