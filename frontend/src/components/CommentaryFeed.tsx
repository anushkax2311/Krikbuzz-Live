import { useFeed } from '../stores/feed'
import { BallMark } from './BallMark'

export function CommentaryFeed({ limit = 30 }: { limit?: number }) {
  const balls = useFeed((s) => s.balls)
  const ai = useFeed((s) => s.aiLines)
  const lines = balls.slice(-limit).reverse()
  if (lines.length === 0) return <p className="rounded-2xl border border-line p-6 text-mute">Commentary appears here with the first ball.</p>
  return (
    <section aria-label="Commentary" className="rounded-3xl border border-line bg-turf">
      <h2 className="border-b border-line px-5 py-4 font-display text-2xl font-semibold">Commentary</h2>
      <ol className="max-h-[34rem] divide-y divide-line overflow-y-auto" aria-live="off">
        {lines.map((b) => (
          <li key={b.seq} className="flex gap-3 px-5 py-3">
            <BallMark frame={b} size="sm" />
            <div className="min-w-0">
              <p className="text-xs text-mute">{b.data.over}.{b.data.ball} · {b.data.bowler.name} to {b.data.striker.name}</p>
              <p className="text-sm text-chalk">{ai[b.seq] ?? b.data.commentary}</p>
            </div>
          </li>
        ))}
      </ol>
    </section>
  )
}
