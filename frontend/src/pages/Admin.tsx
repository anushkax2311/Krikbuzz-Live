import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, describeError } from '../lib/api'
import { useAuth } from '../stores/auth'

/** The button is a convenience. The server refuses the call for anyone who is not an admin. */
export default function Admin() {
  const role = useAuth((s) => s.user?.role)
  const [balls, setBalls] = useState(6)
  const run = useMutation({ mutationFn: () => api.simulate('demo', balls) })

  if (role !== 'ADMIN') {
    return (
      <main className="mx-auto max-w-md px-4 py-24 text-center">
        <h1 className="font-display text-4xl font-bold">Admins only</h1>
        <p className="mt-3 text-mute">This page is for match administrators.</p>
        <Link to="/match" className="mt-6 inline-block rounded-full bg-lime px-6 py-3 font-semibold text-pitch">Back to the match</Link>
      </main>
    )
  }
  return (
    <main className="mx-auto max-w-lg space-y-6 px-4 py-8">
      <div>
        <h1 className="font-display text-4xl font-bold">Admin</h1>
        <p className="text-mute">The demo match bowls by itself. Use this to speed it up.</p>
      </div>
      <section className="space-y-4 rounded-3xl border border-line bg-turf p-6">
        <h2 className="font-display text-2xl font-semibold">Bowl extra balls</h2>
        <label className="block text-sm text-mute" htmlFor="balls">Number of balls (1 to 36)</label>
        <input id="balls" type="number" min={1} max={36} value={balls} onChange={(e) => setBalls(Math.min(36, Math.max(1, Number(e.target.value) || 1)))}
          className="w-28 rounded-xl border border-line bg-pitch px-4 py-3 text-chalk" />
        <div>
          <button onClick={() => run.mutate()} disabled={run.isPending} className="rounded-full bg-lime px-6 py-3 font-semibold text-pitch disabled:opacity-40">
            {run.isPending ? 'Bowling…' : `Bowl ${balls} ${balls === 1 ? 'ball' : 'balls'}`}
          </button>
        </div>
        {run.data && <p role="status" className="text-sm">Bowled balls {run.data.fromSeq} to {run.data.toSeq}.</p>}
        {run.error && <p role="alert" className="text-sm text-wicket">{describeError(run.error)}</p>}
      </section>
    </main>
  )
}
