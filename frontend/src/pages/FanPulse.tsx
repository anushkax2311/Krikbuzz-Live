import { useQuery } from '@tanstack/react-query'
import { Bar, BarChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { REACTIONS, ReactionBar } from '../components/ReactionBar'
import { Skeleton } from '../components/Skeleton'
import { useEventStream } from '../hooks/useEventStream'
import { api, describeError } from '../lib/api'

const tip = { contentStyle: { background: '#131815', border: '1px solid #232b26', borderRadius: 12, color: '#f3f6ef' }, cursor: { fill: 'rgb(198 255 61 / 0.06)' } }

export default function FanPulse() {
  useEventStream('demo')
  const q = useQuery({ queryKey: ['pulse'], queryFn: () => api.pulse('demo'), refetchInterval: 8000 })

  if (q.isLoading) return <main className="mx-auto max-w-4xl space-y-4 px-4 py-8"><Skeleton className="h-24" /><Skeleton className="h-64" /></main>
  if (q.error || !q.data) {
    return (
      <main className="mx-auto max-w-3xl px-4 py-8">
        <div role="alert" className="rounded-2xl border border-wicket p-6">
          <p className="font-semibold">Fan pulse could not be loaded.</p>
          <p className="mt-1 text-sm text-mute">{describeError(q.error)}</p>
          <button onClick={() => void q.refetch()} className="mt-4 rounded-full bg-lime px-5 py-2 text-sm font-semibold text-pitch">Try again</button>
        </div>
      </main>
    )
  }
  const p = q.data
  const total = p.sentiment.positive + p.sentiment.neutral + p.sentiment.negative
  const pct = (n: number) => (total === 0 ? 0 : (n / total) * 100)
  const chart = p.perMinute.map((m) => ({ time: new Date(m.minute).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }), count: m.count }))

  return (
    <main className="mx-auto max-w-4xl space-y-6 px-4 py-8">
      <div>
        <h1 className="font-display text-4xl font-bold">Fan pulse</h1>
        <p className="text-mute">How the crowd feels, from real reactions and chat in the last {p.windowMinutes} minutes.</p>
      </div>
      <ReactionBar />

      {total === 0 ? (
        <p className="rounded-3xl border border-line bg-turf p-8 text-mute">Nobody has reacted yet. Tap a reaction above to start the pulse.</p>
      ) : (
        <>
          <section aria-label="Crowd mood" className="rounded-3xl border border-line bg-turf p-5">
            <h2 className="font-display text-2xl font-semibold">Mood</h2>
            <div className="mt-3 flex h-4 overflow-hidden rounded-full bg-line" role="img"
              aria-label={`${pct(p.sentiment.positive).toFixed(0)}% positive, ${pct(p.sentiment.neutral).toFixed(0)}% neutral, ${pct(p.sentiment.negative).toFixed(0)}% negative`}>
              <div className="bg-lime transition-all duration-700" style={{ width: `${pct(p.sentiment.positive)}%` }} />
              <div className="bg-mute/60 transition-all duration-700" style={{ width: `${pct(p.sentiment.neutral)}%` }} />
              <div className="bg-wicket transition-all duration-700" style={{ width: `${pct(p.sentiment.negative)}%` }} />
            </div>
            <div className="num mt-2 flex justify-between text-lg font-semibold">
              <span className="text-lime">Positive {pct(p.sentiment.positive).toFixed(0)}%</span>
              <span className="text-mute">Neutral {pct(p.sentiment.neutral).toFixed(0)}%</span>
              <span className="text-wicket">Negative {pct(p.sentiment.negative).toFixed(0)}%</span>
            </div>
          </section>

          <section aria-label="Reaction counts" className="grid grid-cols-3 gap-3 sm:grid-cols-6">
            {REACTIONS.map((r) => (
              <div key={r.type} className="rounded-2xl border border-line bg-turf p-4 text-center">
                <p className="text-2xl" aria-hidden>{r.icon}</p>
                <p className="num mt-1 text-2xl font-semibold">{p.reactions[r.type] ?? 0}</p>
                <p className="text-xs text-mute">{r.label}</p>
              </div>
            ))}
          </section>

          <section className="rounded-3xl border border-line bg-turf p-5">
            <h2 className="font-display text-2xl font-semibold">Excitement</h2>
            <p className="mb-3 text-sm text-mute">Reactions per minute. {p.reactionsLastMinute} in the last minute.</p>
            <div className="h-56">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chart}>
                  <XAxis dataKey="time" stroke="#93a09a" fontSize={12} />
                  <YAxis allowDecimals={false} stroke="#93a09a" fontSize={12} width={28} />
                  <Tooltip {...tip} />
                  <Bar dataKey="count" name="Reactions" fill="#c6ff3d" radius={[6, 6, 0, 0]} isAnimationActive={false} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </section>
        </>
      )}
    </main>
  )
}
