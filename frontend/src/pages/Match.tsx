import { Link } from 'react-router-dom'
import { InningsSummaries } from '../components/InningsSummaries'
import { WicketAlerts } from '../components/WicketAlerts'
import { CommentaryFeed } from '../components/CommentaryFeed'
import { WinProbabilityBar } from '../components/WinProbabilityBar'
import { ReactionBar } from '../components/ReactionBar'
import { ConnectionBadge } from '../components/ConnectionBadge'
import { Scoreboard } from '../components/Scoreboard'
import { ScorecardTabs } from '../components/ScorecardTabs'
import { useBallStream } from '../hooks/useBallStream'
import { useEventStream } from '../hooks/useEventStream'
import { useMatch } from '../hooks/useMatch'
import { describeError } from '../lib/api'
import { useFeed } from '../stores/feed'

const MATCH = 'demo'

export default function Match() {
  useBallStream(MATCH)
  useEventStream(MATCH)
  const { match, scorecard, error, reload } = useMatch(MATCH)
  const innings = useFeed((s) => s.balls.at(-1)?.data.innings)

  return (
    <main className="mx-auto max-w-6xl space-y-6 px-4 py-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="font-display text-4xl font-bold">Match centre</h1>
        <div className="flex flex-wrap items-center gap-3"><WicketAlerts /><ConnectionBadge /></div>
      </div>

      {error ? (
        <div role="alert" className="rounded-2xl border border-wicket p-6">
          <p className="font-semibold">The match could not be loaded.</p>
          <p className="mt-1 text-sm text-mute">{describeError(error)}</p>
          <button onClick={reload} className="mt-4 rounded-full bg-lime px-5 py-2 text-sm font-semibold text-pitch">Try again</button>
        </div>
      ) : (
        <>
          <Scoreboard match={match} />
          <ReactionBar />
          <WinProbabilityBar teams={match ? [match.home, match.away] : []} />
          <div className="grid gap-6 lg:grid-cols-5">
            <div className="min-w-0 lg:col-span-3">
              <ScorecardTabs innings={scorecard?.innings} teams={match ? [match.home, match.away] : []} activeNumber={innings} />
            </div>
            <div className="min-w-0 lg:col-span-2"><CommentaryFeed /></div>
          </div>
          <InningsSummaries matchId={MATCH} />
        </>
      )}
      <p className="text-sm text-mute"><Link className="text-lime underline" to="/predictions">Predict the next over</Link> or join the <Link className="text-lime underline" to="/chat">fan chat</Link>.</p>
    </main>
  )
}
