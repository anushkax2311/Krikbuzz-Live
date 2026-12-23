import { Link } from 'react-router-dom'
import { ConnectionBadge } from '../components/ConnectionBadge'
import { Scoreboard } from '../components/Scoreboard'
import { useBallStream } from '../hooks/useBallStream'
import { useMatch } from '../hooks/useMatch'

const features = [
  ['Ball-by-ball, instantly', 'Every delivery is stored first, then pushed to everyone watching. Reconnect and you get exactly the balls you missed.'],
  ['Commentary from the data', 'Each line is checked against its own delivery. If the AI claims a wicket that did not happen, the plain line stays.'],
  ['Ask the match', 'Questions are answered from the scorecard, so the numbers are always the stored ones. Anything it cannot know, it says so.'],
  ['Predict every over', 'Pick 0-5, 6-10 or 11+ before the over starts. Ten points for the exact bucket, three for the neighbour.'],
] as const

export default function Landing() {
  useBallStream('demo')
  const { match } = useMatch('demo')
  return (
    <main className="floodlit">
      <section className="mx-auto max-w-6xl px-4 pb-16 pt-12 sm:pt-20">
        <div className="mb-8 flex flex-wrap items-center gap-4">
          <ConnectionBadge />
          <span className="text-sm text-mute">A match is always being played here.</span>
        </div>
        <h1 className="font-display text-6xl font-bold leading-[0.9] sm:text-8xl">
          Every ball<br />has a brain.
        </h1>
        <p className="mt-6 max-w-xl text-lg text-chalk/80">
          Live cricket with commentary written from the data, predictions for every over, and a companion that only answers what the scorecard can prove.
        </p>
        <div className="mt-8 flex flex-wrap gap-3">
          <Link to="/match" className="rounded-full bg-lime px-6 py-3 font-semibold text-pitch hover:bg-lime-dim">Watch the live match</Link>
          <Link to="/signup" className="rounded-full border border-line px-6 py-3 font-semibold hover:border-lime">Create a free account</Link>
        </div>
        <div className="mt-12"><Scoreboard match={match} compact /></div>
      </section>

      <section className="mx-auto max-w-6xl px-4 pb-24">
        <dl className="grid gap-px overflow-hidden rounded-3xl border border-line bg-line sm:grid-cols-2">
          {features.map(([title, text]) => (
            <div key={title} className="bg-turf p-6 sm:p-8">
              <dt className="font-display text-2xl font-semibold text-lime">{title}</dt>
              <dd className="mt-2 max-w-md text-chalk/80">{text}</dd>
            </div>
          ))}
        </dl>
      </section>
    </main>
  )
}
