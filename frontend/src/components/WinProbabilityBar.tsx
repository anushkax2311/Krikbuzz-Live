import { useQuery } from '@tanstack/react-query'
import { api } from '../lib/api'
import type { Team } from '../types/api'
import { Skeleton } from './Skeleton'

/** Always labelled as an estimate, with the model's own inputs one click away. */
export function WinProbabilityBar({ teams }: { teams: Team[] }) {
  const q = useQuery({ queryKey: ['win'], queryFn: () => api.winProbability('demo'), refetchInterval: 6000 })
  if (q.isLoading) return <Skeleton className="h-28" />
  if (!q.data) return null
  const w = q.data
  const batting = teams.find((t) => t.id === w.battingTeamId)
  const bowling = teams.find((t) => t.id === w.bowlingTeamId)
  return (
    <section aria-label="Win probability estimate" className="rounded-3xl border border-line bg-turf p-5">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="font-display text-2xl font-semibold">Win probability <span className="ml-2 rounded-full border border-line px-2 py-0.5 align-middle font-body text-xs font-normal text-mute">Estimate</span></h2>
        {w.projectedScore !== null && <p className="text-sm text-mute">Projected total about {Math.round(w.projectedScore)}</p>}
      </div>
      <div className="mt-4 flex h-4 overflow-hidden rounded-full bg-line" role="img" aria-label={`${batting?.name ?? 'Batting side'} ${w.battingWinPct}%, ${bowling?.name ?? 'Fielding side'} ${w.bowlingWinPct}%`}>
        <div className="bg-lime transition-all duration-700" style={{ width: `${w.battingWinPct}%` }} />
      </div>
      <div className="num mt-2 flex justify-between text-xl font-semibold">
        <span className="text-lime">{batting?.code ?? 'BAT'} {w.battingWinPct.toFixed(1)}%</span>
        <span>{w.bowlingWinPct.toFixed(1)}% {bowling?.code ?? 'FLD'}</span>
      </div>
      <details className="mt-3 text-sm text-mute">
        <summary className="cursor-pointer text-chalk/80">How is this worked out?</summary>
        <p className="mt-2">{w.explanation}</p>
        <p className="mt-1">Model: {w.model}. Built on the match's own ball probabilities, so it is an estimate, not a certainty.</p>
      </details>
    </section>
  )
}
