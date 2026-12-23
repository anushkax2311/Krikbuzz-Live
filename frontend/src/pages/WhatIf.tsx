import { useMutation, useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { api, describeError } from '../lib/api'
import { useBallStream } from '../hooks/useBallStream'
import type { Snapshot, WhatIfRequest } from '../types/api'
import { useToasts } from '../stores/toast'

const PRESETS: { label: string; body: WhatIfRequest }[] = [
  { label: 'Next over produces 15 runs', body: { type: 'RUNS', overs: 1, runs: 15 } },
  { label: 'Batting team loses two wickets', body: { type: 'WICKETS', wickets: 2 } },
  { label: 'Next three overs produce 30 runs', body: { type: 'RUNS', overs: 3, runs: 30 } },
]

function Card({ title, s, hypothetical }: { title: string; s: Snapshot; hypothetical?: boolean }) {
  return (
    <div className={`rounded-3xl p-6 ${hypothetical ? 'border-2 border-dashed border-lime/70 bg-lime/5' : 'border border-line bg-turf'}`}>
      <p className="text-sm text-mute">{title}</p>
      <p className="num mt-1 text-6xl font-bold">{s.runs}<span className="text-mute">/</span><span className="text-lime">{s.wickets}</span></p>
      <p className="text-sm text-mute">after {s.overs} overs</p>
      <p className="num mt-4 text-4xl font-semibold text-lime">{s.battingWinPct.toFixed(1)}%</p>
      <p className="text-sm text-mute">batting side wins{s.projectedScore !== null ? `, projected total ${Math.round(s.projectedScore)}` : ''}</p>
    </div>
  )
}

export default function WhatIf() {
  useBallStream('demo')
  const push = useToasts((s) => s.push)
  const [overs, setOvers] = useState('2')
  const [runs, setRuns] = useState('20')
  const [wickets, setWickets] = useState('1')
  const now = useQuery({ queryKey: ['win'], queryFn: () => api.winProbability('demo') })
  const run = useMutation({ mutationFn: (b: WhatIfRequest) => api.whatIf('demo', b), onError: (e) => push('error', describeError(e)) })

  const custom = (type: 'RUNS' | 'WICKETS') => (e: FormEvent) => {
    e.preventDefault()
    run.mutate(type === 'RUNS' ? { type, overs: Number(overs), runs: Number(runs) } : { type, wickets: Number(wickets) })
  }
  const field = 'w-24 rounded-xl border border-line bg-pitch px-3 py-2 text-chalk'

  return (
    <main className="mx-auto max-w-4xl space-y-6 px-4 py-8">
      <div>
        <h1 className="font-display text-4xl font-bold">What if</h1>
        <p className="mt-1 max-w-2xl text-chalk/80">Try a scenario and see how the win estimate moves. It runs on a copy of the situation, so the real match is never touched.</p>
        {now.data && <p className="mt-2 text-sm text-mute">Now: {now.data.inputs.runs}/{now.data.inputs.wickets} after {now.data.inputs.oversBowled} overs, innings {now.data.innings}.</p>}
      </div>

      <div className="flex flex-wrap gap-2" role="group" aria-label="Quick scenarios">
        {PRESETS.map((p) => (
          <button key={p.label} disabled={run.isPending} onClick={() => run.mutate(p.body)} className="rounded-full border border-line px-4 py-2 text-sm hover:border-lime disabled:opacity-50">{p.label}</button>
        ))}
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <form onSubmit={custom('RUNS')} className="flex flex-wrap items-end gap-3 rounded-2xl border border-line bg-turf p-4">
          <label className="text-sm">Overs<input type="number" min={1} max={20} value={overs} onChange={(e) => setOvers(e.target.value)} className={`${field} mt-1 block`} /></label>
          <label className="text-sm">Runs<input type="number" min={0} max={200} value={runs} onChange={(e) => setRuns(e.target.value)} className={`${field} mt-1 block`} /></label>
          <button className="rounded-full bg-lime px-5 py-2 font-semibold text-pitch">Add runs</button>
        </form>
        <form onSubmit={custom('WICKETS')} className="flex flex-wrap items-end gap-3 rounded-2xl border border-line bg-turf p-4">
          <label className="text-sm">Wickets lost<input type="number" min={1} max={10} value={wickets} onChange={(e) => setWickets(e.target.value)} className={`${field} mt-1 block`} /></label>
          <button className="rounded-full bg-lime px-5 py-2 font-semibold text-pitch">Lose wickets</button>
        </form>
      </div>

      {run.data ? (
        <section aria-label="Result" className="space-y-4">
          <p role="note" className="rounded-xl border border-lime/60 px-4 py-3 text-sm"><strong>Hypothetical.</strong> {run.data.disclaimer}</p>
          <h2 className="font-display text-2xl font-semibold">{run.data.scenario}</h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <Card title="Actual match" s={run.data.actual} />
            <Card title="If this happened" s={run.data.ifThisHappens} hypothetical />
          </div>
        </section>
      ) : <p className="rounded-2xl border border-line p-6 text-mute">Pick a scenario above to compare it with the real situation.</p>}
    </main>
  )
}
