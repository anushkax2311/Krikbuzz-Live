import { useQuery } from '@tanstack/react-query'
import { api, describeError } from '../lib/api'
import { Skeleton } from './Skeleton'

export function InningsSummaries({ matchId }: { matchId: string }) {
  const { data, error, isPending } = useQuery({ queryKey: ['summaries', matchId], queryFn: () => api.summaries(matchId) })
  return (
    <section aria-labelledby="summaries" className="rounded-3xl border border-line bg-turf p-5">
      <h2 id="summaries" className="font-display text-2xl font-semibold">Innings summaries</h2>
      {isPending ? <Skeleton className="mt-3 h-24" />
        : error ? <p role="alert" className="mt-3 text-sm text-wicket">{describeError(error)}</p>
        : data.length === 0 ? <p className="mt-3 text-mute">A summary appears when an innings ends.</p>
        : (
          <ul className="mt-3 grid gap-4 md:grid-cols-2">
            {data.slice(0, 2).map((s) => (
              <li key={`${s.cycle}-${s.innings}`} className="rounded-2xl border border-line p-4">
                <h3 className="font-semibold">Match {s.cycle}, innings {s.innings}</h3>
                <p className="text-xs text-mute">{s.source === 'AI' ? 'Worded by AI from the scorecard' : 'Built from the scorecard'}</p>
                <ul className="mt-2 list-disc space-y-1 pl-5 text-sm">{s.content.highlights.map((h) => <li key={h}>{h}</li>)}</ul>
                {s.content.turningPoints.length > 0 && <p className="mt-2 text-sm text-mute">{s.content.turningPoints.join('. ')}.</p>}
              </li>
            ))}
          </ul>
        )}
    </section>
  )
}
