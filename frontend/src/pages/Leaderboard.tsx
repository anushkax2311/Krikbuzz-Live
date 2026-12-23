import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { Skeleton } from '../components/Skeleton'
import { api, describeError } from '../lib/api'
import { useAuth } from '../stores/auth'

export default function Leaderboard() {
  const me = useAuth((s) => s.user)
  const board = useQuery({ queryKey: ['leaderboard'], queryFn: () => api.leaderboard('demo'), refetchInterval: 5000 })

  return (
    <main className="mx-auto max-w-3xl space-y-6 px-4 py-8">
      <h1 className="font-display text-4xl font-bold">Leaderboard</h1>
      {board.isLoading ? <Skeleton className="h-64" /> : board.error ? (
        <div role="alert" className="rounded-2xl border border-wicket p-6">
          <p className="font-semibold">The leaderboard could not be loaded.</p>
          <p className="mt-1 text-sm text-mute">{describeError(board.error)}</p>
          <button onClick={() => void board.refetch()} className="mt-4 rounded-full bg-lime px-5 py-2 text-sm font-semibold text-pitch">Try again</button>
        </div>
      ) : board.data!.length === 0 ? (
        <div className="rounded-2xl border border-line p-8">
          <p className="font-semibold">Nobody has scored yet.</p>
          <p className="mt-1 text-mute">Points appear once a predicted over finishes.</p>
          <Link to="/predictions" className="mt-4 inline-block rounded-full bg-lime px-5 py-2 text-sm font-semibold text-pitch">Make a prediction</Link>
        </div>
      ) : (
        <table className="w-full text-left">
          <caption className="sr-only">Prediction leaderboard</caption>
          <thead className="text-sm text-mute"><tr><th className="pb-2 font-medium">Rank</th><th className="pb-2 font-medium">Fan</th><th className="pb-2 text-right font-medium">Exact</th><th className="pb-2 text-right font-medium">Scored</th><th className="pb-2 text-right font-medium">Points</th></tr></thead>
          <tbody>
            {board.data!.map((e) => (
              <tr key={e.userId} className={`border-t border-line ${e.userId === me?.id ? 'bg-lime/10' : ''}`}>
                <td className="num py-3 text-2xl font-semibold">{e.rank}</td>
                <td className="py-3">{e.name}{e.userId === me?.id && <span className="ml-2 text-xs text-lime">you</span>}</td>
                <td className="num py-3 text-right">{e.exact}</td>
                <td className="num py-3 text-right text-mute">{e.scored}</td>
                <td className="num py-3 text-right text-3xl font-bold text-lime">{e.points}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </main>
  )
}
