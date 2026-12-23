import { useMutation } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { api, describeError } from '../lib/api'
import { useAuth } from '../stores/auth'
import { useToasts } from '../stores/toast'
import type { ReactionType } from '../types/api'

export const REACTIONS: { type: ReactionType; icon: string; label: string }[] = [
  { type: 'FIRE', icon: '🔥', label: 'Fire' },
  { type: 'CLAP', icon: '👏', label: 'Clap' },
  { type: 'WOW', icon: '😮', label: 'Wow' },
  { type: 'LAUGH', icon: '😂', label: 'Laugh' },
  { type: 'SAD', icon: '😢', label: 'Sad' },
  { type: 'ANGRY', icon: '😡', label: 'Angry' },
]

export function ReactionBar() {
  const token = useAuth((s) => s.token)
  const toast = useToasts((s) => s.push)
  const send = useMutation({
    mutationFn: (type: ReactionType) => api.react('demo', type),
    onError: (e) => toast('error', describeError(e)),
  })
  return (
    <section aria-label="React to the match" className="flex flex-wrap items-center gap-3 rounded-3xl border border-line bg-turf p-4">
      <p className="mr-2 font-display text-xl font-semibold">React</p>
      {REACTIONS.map((r) => (
        <button key={r.type} disabled={!token || send.isPending} onClick={() => send.mutate(r.type)} aria-label={r.label}
          className="rounded-full border border-line px-4 py-2 text-xl transition active:scale-90 enabled:hover:border-lime disabled:opacity-40">
          {r.icon}
        </button>
      ))}
      {!token && <p className="text-sm text-mute"><Link className="text-lime underline" to="/login">Log in</Link> to react.</p>}
    </section>
  )
}
