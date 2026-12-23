import { AnimatePresence, motion } from 'framer-motion'
import { useFeed } from '../stores/feed'
import { oversText, runRate } from '../lib/cricket'
import type { MatchSummary } from '../types/api'
import { AnimatedNumber } from './AnimatedNumber'
import { BallMark } from './BallMark'
import { Skeleton } from './Skeleton'
import { TeamMark } from './TeamMark'

export function Scoreboard({ match, compact = false }: { match?: MatchSummary; compact?: boolean }) {
  const balls = useFeed((s) => s.balls)
  const latest = balls.at(-1)

  if (!latest) return <Skeleton className={compact ? 'h-56' : 'h-72'} />

  const d = latest.data
  const { runs, wickets, legalBalls, target } = d.score
  // Teams bat in turn; the first innings of an odd-numbered game is the home side.
  const homeFirst = d.cycle % 2 === 1
  const battingHome = (d.innings === 1) === homeFirst
  const batting = match && (battingHome ? match.home : match.away)
  const bowling = match && (battingHome ? match.away : match.home)
  const thisOver = balls.filter((b) => b.data.cycle === d.cycle && b.data.innings === d.innings && b.data.over === d.over)
  const event = d.wicket ? 'wicket' : d.runs.bat === 6 ? 'six' : d.runs.bat === 4 ? 'four' : null
  const need = target === null ? null : Math.max(0, target - runs)
  const ballsLeft = 120 - legalBalls

  return (
    <section aria-label="Scoreboard" className="relative overflow-hidden rounded-3xl border border-line bg-turf">
      <AnimatePresence>
        {event && (
          <motion.div key={latest.seq} initial={{ opacity: 0.55 }} animate={{ opacity: 0 }} transition={{ duration: 1.1 }}
            className={`pointer-events-none absolute inset-0 ${event === 'wicket' ? 'bg-wicket/40' : 'bg-lime/25'}`} aria-hidden />
        )}
      </AnimatePresence>

      <div className="flex items-center justify-between gap-4 px-5 pt-5 sm:px-8">
        <div className="flex items-center gap-3">
          <TeamMark team={batting} size={compact ? 40 : 52} />
          <div>
            <p className="font-display text-xl font-semibold leading-none sm:text-2xl">{batting?.name ?? 'Batting side'}</p>
            <p className="mt-1 text-sm text-mute">Innings {d.innings} · v {bowling?.name ?? 'fielding side'}</p>
          </div>
        </div>
        <p className="text-right text-sm text-mute">Game {d.cycle}</p>
      </div>

      <div className="flex flex-wrap items-end gap-x-8 gap-y-2 px-5 pb-2 pt-4 sm:px-8">
        <p className="num text-[5.5rem] font-bold leading-[0.85] sm:text-[8rem]" aria-label={`${runs} for ${wickets}`}>
          <AnimatedNumber value={runs} />
          <span className="text-mute">/</span>
          <span className="text-lime"><AnimatedNumber value={wickets} /></span>
        </p>
        <dl className="mb-1 grid grid-cols-2 gap-x-8 gap-y-1 text-sm sm:text-base">
          <div><dt className="text-mute">Overs</dt><dd className="num text-2xl font-semibold">{oversText(legalBalls)}</dd></div>
          <div><dt className="text-mute">Run rate</dt><dd className="num text-2xl font-semibold">{runRate(runs, legalBalls).toFixed(2)}</dd></div>
          {need !== null && (
            <>
              <div><dt className="text-mute">Need</dt><dd className="num text-2xl font-semibold text-lime">{need} from {ballsLeft}</dd></div>
              <div><dt className="text-mute">Required rate</dt><dd className="num text-2xl font-semibold">{ballsLeft > 0 ? ((need * 6) / ballsLeft).toFixed(2) : '–'}</dd></div>
            </>
          )}
        </dl>
      </div>

      <div className="border-t border-line px-5 py-4 sm:px-8">
        <p className="mb-2 text-sm text-mute">Over {d.over}</p>
        <ol className="flex flex-wrap gap-2" aria-label="This over">
          {thisOver.map((b) => <li key={b.seq}><BallMark frame={b} size={compact ? 'sm' : 'md'} /></li>)}
        </ol>
        <AnimatePresence mode="wait">
          <motion.p key={latest.seq} initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }} transition={{ duration: 0.2 }}
            className="mt-3 min-h-6 text-base text-chalk">
            {d.commentary}
          </motion.p>
        </AnimatePresence>
      </div>
    </section>
  )
}
