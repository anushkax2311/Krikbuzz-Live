import { useQuery } from '@tanstack/react-query'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { Skeleton } from '../components/Skeleton'
import { useEventStream } from '../hooks/useEventStream'
import { api, describeError } from '../lib/api'
import { useAuth } from '../stores/auth'
import { useChat } from '../stores/chat'
import { useToasts } from '../stores/toast'

const MATCH = 'demo'

export default function Chat() {
  useEventStream(MATCH)
  const { messages, seed, add } = useChat()
  const token = useAuth((s) => s.token)
  const push = useToasts((s) => s.push)
  const [text, setText] = useState('')
  const [sending, setSending] = useState(false)
  const end = useRef<HTMLLIElement>(null)
  const history = useQuery({ queryKey: ['chat', MATCH], queryFn: () => api.chat(MATCH), staleTime: 0 })

  useEffect(() => { if (history.data) history.data.forEach(add) }, [history.data, add])
  useEffect(() => { end.current?.scrollIntoView({ block: 'end' }) }, [messages.length])
  useEffect(() => () => seed([]), [seed])

  async function send(e: FormEvent) {
    e.preventDefault()
    const value = text.trim()
    if (!value || sending) return
    setSending(true)
    try {
      add(await api.say(MATCH, value))   // the live push may arrive too; the id keeps it single
      setText('')
    } catch (error) {
      push('error', describeError(error))
    } finally { setSending(false) }
  }

  return (
    <main className="mx-auto flex max-w-3xl flex-col gap-4 px-4 py-8">
      <h1 className="font-display text-4xl font-bold">Fan chat</h1>
      <section aria-label="Messages" className="rounded-3xl border border-line bg-turf">
        {history.isLoading ? <Skeleton className="m-4 h-64" /> : (
          <ol className="h-[26rem] space-y-3 overflow-y-auto p-5" aria-live="polite">
            {messages.length === 0 && <li className="text-mute">No messages yet. Say something about the match.</li>}
            {messages.map((m) => (
              <li key={m.id}><span className="font-semibold text-lime">{m.name}</span> <span className="text-chalk/90">{m.text}</span></li>
            ))}
            <li ref={end} aria-hidden />
          </ol>
        )}
      </section>
      {token ? (
        <form onSubmit={send} className="flex gap-3">
          <label className="sr-only" htmlFor="chat-text">Message</label>
          <input id="chat-text" value={text} onChange={(e) => setText(e.target.value)} maxLength={280} placeholder="What a brilliant six!"
            className="min-w-0 flex-1 rounded-full border border-line bg-turf px-5 py-3 placeholder:text-mute" />
          <button disabled={sending || !text.trim()} className="rounded-full bg-lime px-6 py-3 font-semibold text-pitch disabled:opacity-50">Send</button>
        </form>
      ) : (
        <p className="rounded-2xl border border-line p-4 text-mute"><Link to="/login" className="text-lime underline">Log in</Link> to join the chat.</p>
      )}
    </main>
  )
}
