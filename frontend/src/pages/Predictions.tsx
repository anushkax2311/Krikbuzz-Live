import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Lock } from 'lucide-react'
import { ConnectionBadge } from '../components/ConnectionBadge'
import { Skeleton } from '../components/Skeleton'
import { useBallStream } from '../hooks/useBallStream'
import { api, describeError } from '../lib/api'
import { useFeed } from '../stores/feed'
import { useToasts } from '../stores/toast'

const MATCH = 'demo'
const BUCKETS = ['0-5', '6-10', '11+'] as const
const OVERS_AHEAD = 3

export default function Predictions() {
  useBallStream(MATCH)
  const queryClient = useQueryClient()
  const push = useToasts((s) => s.push)
  const latest = useFeed((s) => s.balls.at(-1))
  const mine = useQuery({ queryKey: ['mine', MATCH], queryFn: () => api.myPredictions(MATCH), refetchInterval: 6000 })

  const place = useMutation({
    mutationFn: (v: { innings: number; over: number; bucket: string }) => api.predict(MATCH, v),
    onSuccess: (p) => { push('success', `Prediction saved: over ${p.over}, ${p.bucket} runs.`); void queryClient.invalidateQueries({ queryKey: ['mine', MATCH] }) },
    onError: (e) => { push('error', describeError(e)); void queryClient.invalidateQueries({ queryKey: ['mine', MATCH] }) },
  })

  if (!latest) return <main className="mx-auto max-w-3xl px-4 py-8"><Skeleton className="h-72" /></main>

  const { innings, cycle, over, score } = latest.data
  // The latest ball's over has started, so it is locked; the next over is the first open one.
  const firstOpen = over + 1
  const overs = Array.from({ length: OVERS_AHEAD }, (_, i) => firstOpen + i).filter((o) => o <= 20)
  const ballsToLock = 6 - (score.legalBalls % 6 || 6)
  const placed = new Map((mine.data ?? []).filter((p) => p.cycle === cycle && p.innings === innings).map((p) => [p.over, p]))

  return (
    <main className="mx-auto max-w-3xl space-y-6 px-4 py-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="font-display text-4xl font-bold">Predict the over</h1>
        <ConnectionBadge />
      </div>
      <p className="text-chalk/80">Pick how many runs the over will produce, extras included. Exact bucket scores 10, the neighbouring bucket 3. An over locks when its first ball is bowled.</p>

      <ul className="space-y-4">
        <li className="flex items-center gap-3 rounded-2xl border border-line bg-turf px-5 py-4 text-mute">
          <Lock size={18} /> Over {over} is in progress and locked.
        </li>
        {overs.map((o, index) => {
          const existing = placed.get(o)
          return (
            <li key={o} className="rounded-2xl border border-line bg-turf p-5">
              <div className="flex flex-wrap items-baseline justify-between gap-2">
                <h2 className="font-display text-2xl font-semibold">Over {o}</h2>
                <p className="text-sm text-mute">
                  {index === 0 ? (ballsToLock === 0 ? 'Locks with the next ball' : `Locks after ${ballsToLock} more legal ball${ballsToLock === 1 ? '' : 's'}`) : 'Open for predictions'}
                </p>
              </div>
              <div role="group" aria-label={`Prediction for over ${o}`} className="mt-4 grid grid-cols-3 gap-3">
                {BUCKETS.map((b) => {
                  const chosen = existing?.bucket === b
                  return (
                    <button key={b} disabled={!!existing || place.isPending} aria-pressed={chosen}
                      onClick={() => place.mutate({ innings, over: o, bucket: b })}
                      className={`num rounded-xl border py-4 text-2xl font-semibold ${chosen ? 'border-lime bg-lime text-pitch' : 'border-line hover:border-lime disabled:opacity-40 disabled:hover:border-line'}`}>
                      {b}
                    </button>
                  )
                })}
              </div>
              {existing && <p className="mt-3 text-sm text-mute">Your prediction is locked in.</p>}
            </li>
          )
        })}
      </ul>

      <section aria-label="Your predictions">
        <h2 className="mb-3 font-display text-2xl font-semibold">Your predictions</h2>
        {mine.isLoading ? <Skeleton className="h-24" /> : (mine.data ?? []).length === 0 ? (
          <p className="rounded-2xl border border-line p-6 text-mute">No predictions yet. Pick a bucket for an upcoming over above.</p>
        ) : (
          <table className="w-full text-left text-sm">
            <thead className="text-mute"><tr><th className="pb-2 font-medium">Over</th><th className="pb-2 font-medium">Pick</th><th className="pb-2 font-medium">Status</th><th className="pb-2 text-right font-medium">Points</th></tr></thead>
            <tbody>
              {mine.data!.map((p) => (
                <tr key={p.id} className="border-t border-line">
                  <td className="py-2">Innings {p.innings}, over {p.over}</td>
                  <td className="num py-2">{p.bucket}</td>
                  <td className="py-2 text-mute">{p.status === 'OPEN' ? 'Waiting' : p.status === 'SCORED' ? 'Scored' : 'Void, over never started'}</td>
                  <td className="num py-2 text-right text-lg font-semibold text-lime">{p.status === 'SCORED' ? p.points : ''}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </main>
  )
}
