import { useQuery } from '@tanstack/react-query'
import { useEffect } from 'react'
import { Bar, BarChart, CartesianGrid, Cell, ComposedChart, Line, ReferenceDot, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { Skeleton } from '../components/Skeleton'
import { useBallStream } from '../hooks/useBallStream'
import { api, describeError } from '../lib/api'
import { useFeed } from '../stores/feed'

const axis = { stroke: '#93a09a', fontSize: 12 }
const tip = { contentStyle: { background: '#131815', border: '1px solid #232b26', borderRadius: 12, color: '#f3f6ef' }, cursor: { fill: 'rgb(198 255 61 / 0.06)' } }
const LABELS: Record<string, string> = { '0': 'Dot', '1': '1', '2': '2', '3': '3', '4': 'Four', '6': 'Six', extras: 'Extras', wickets: 'Wicket' }

function Panel({ title, note, children }: { title: string; note?: string; children: React.ReactNode }) {
  return (
    <section className="rounded-3xl border border-line bg-turf p-5">
      <h2 className="font-display text-2xl font-semibold">{title}</h2>
      {note && <p className="mb-3 text-sm text-mute">{note}</p>}
      <div className="h-64">{children}</div>
    </section>
  )
}

export default function Analytics() {
  useBallStream('demo')
  const lastSeq = useFeed((s) => s.lastSeq)
  const q = useQuery({ queryKey: ['analytics'], queryFn: () => api.analytics('demo') })
  const refetch = q.refetch
  // New data every few balls is plenty for charts.
  useEffect(() => { if (lastSeq > 0 && lastSeq % 3 === 0) void refetch() }, [lastSeq, refetch])

  if (q.isLoading) return <main className="mx-auto max-w-6xl space-y-4 px-4 py-8"><Skeleton className="h-24" /><Skeleton className="h-72" /></main>
  if (q.error || !q.data) {
    return (
      <main className="mx-auto max-w-3xl px-4 py-8">
        <div role="alert" className="rounded-2xl border border-wicket p-6">
          <p className="font-semibold">Analytics could not be loaded.</p>
          <p className="mt-1 text-sm text-mute">{describeError(q.error)}</p>
          <button onClick={() => void refetch()} className="mt-4 rounded-full bg-lime px-5 py-2 text-sm font-semibold text-pitch">Try again</button>
        </div>
      </main>
    )
  }
  const a = q.data
  if (a.overs.length === 0) return <main className="mx-auto max-w-3xl px-4 py-16 text-mute">Charts appear once the first over has been bowled.</main>

  const last = a.overs.at(-1)!
  const dist = Object.entries(a.distribution).map(([key, count]) => ({ name: LABELS[key] ?? key, count, key }))
  const wicketDots = a.wickets.map((w) => ({ ...w, runRate: a.overs.find((o) => o.over === w.over)?.runRate ?? 0 }))

  return (
    <main className="mx-auto max-w-6xl space-y-6 px-4 py-8">
      <div>
        <h1 className="font-display text-4xl font-bold">Match analytics</h1>
        <p className="text-mute">Innings {a.innings}, built from every stored ball.{a.target ? ` Target ${a.target}.` : ''}</p>
      </div>

      <dl className="grid grid-cols-2 gap-px overflow-hidden rounded-3xl border border-line bg-line sm:grid-cols-4">
        {[['Run rate', last.runRate.toFixed(2)], ['Dot balls', `${a.dotBallPct}%`], ['Boundary balls', `${a.boundaryPct}%`], ['Wickets', String(a.wickets.length)]].map(([k, v]) => (
          <div key={k} className="bg-turf p-5"><dt className="text-sm text-mute">{k}</dt><dd className="num text-4xl font-bold text-lime">{v}</dd></div>
        ))}
      </dl>

      <div className="grid gap-6 lg:grid-cols-2">
        <Panel title="Runs per over" note="Red bars are overs with a wicket.">
          <ResponsiveContainer>
            <BarChart data={a.overs}>
              <CartesianGrid stroke="#232b26" vertical={false} />
              <XAxis dataKey="over" {...axis} /><YAxis {...axis} allowDecimals={false} /><Tooltip {...tip} formatter={(v) => [`${v} runs`, 'Over']} labelFormatter={(o) => `Over ${o}`} />
              <Bar dataKey="runs" radius={[6, 6, 0, 0]}>
                {a.overs.map((o) => <Cell key={o.over} fill={o.wickets > 0 ? '#ff5a4e' : '#c6ff3d'} />)}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </Panel>

        <Panel title={a.target ? 'Current vs required rate' : 'Run rate progression'} note={a.target ? 'Runs per over at the end of each over.' : 'Cumulative run rate, with wickets marked.'}>
          <ResponsiveContainer>
            <ComposedChart data={a.overs}>
              <CartesianGrid stroke="#232b26" vertical={false} />
              <XAxis dataKey="over" {...axis} /><YAxis {...axis} /><Tooltip {...tip} labelFormatter={(o) => `After over ${o}`} />
              <Line type="monotone" dataKey="runRate" name="Run rate" stroke="#c6ff3d" strokeWidth={3} dot={false} />
              {a.target && <Line type="monotone" dataKey="requiredRate" name="Required rate" stroke="#f3f6ef" strokeDasharray="5 5" dot={false} />}
              {wicketDots.map((w) => <ReferenceDot key={`${w.over}-${w.ball}-${w.score}`} x={w.over} y={w.runRate} r={5} fill="#ff5a4e" stroke="none" />)}
            </ComposedChart>
          </ResponsiveContainer>
        </Panel>

        <Panel title="Momentum" note="Last three overs' average minus the innings run rate. Above zero means speeding up.">
          <ResponsiveContainer>
            <BarChart data={a.overs}>
              <CartesianGrid stroke="#232b26" vertical={false} />
              <XAxis dataKey="over" {...axis} /><YAxis {...axis} /><Tooltip {...tip} formatter={(v) => [Number(v).toFixed(2), 'Momentum']} labelFormatter={(o) => `Over ${o}`} />
              <Bar dataKey="momentum" radius={[4, 4, 4, 4]}>
                {a.overs.map((o) => <Cell key={o.over} fill={o.momentum >= 0 ? '#c6ff3d' : '#93a09a'} />)}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </Panel>

        <Panel title="How the balls went" note="Every delivery in the innings, by outcome.">
          <ResponsiveContainer>
            <BarChart data={dist} layout="vertical" margin={{ left: 16 }}>
              <CartesianGrid stroke="#232b26" horizontal={false} />
              <XAxis type="number" {...axis} allowDecimals={false} /><YAxis type="category" dataKey="name" {...axis} width={60} />
              <Tooltip {...tip} formatter={(v) => [`${v} balls`, '']} />
              <Bar dataKey="count" radius={[0, 6, 6, 0]}>
                {dist.map((d) => <Cell key={d.key} fill={d.key === 'wickets' ? '#ff5a4e' : d.key === '4' || d.key === '6' ? '#c6ff3d' : '#93a09a'} />)}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </Panel>
      </div>

      <section aria-label="Wickets">
        <h2 className="mb-3 font-display text-2xl font-semibold">Wickets</h2>
        {a.wickets.length === 0 ? <p className="rounded-2xl border border-line p-5 text-mute">No wickets yet this innings.</p> : (
          <ol className="grid gap-2 sm:grid-cols-2">
            {a.wickets.map((w, i) => (
              <li key={i} className="flex justify-between rounded-xl border border-line px-4 py-3"><span>{w.batter} <span className="text-mute">{w.type.toLowerCase().replace('_', ' ')}</span></span><span className="num text-lg">{w.score}/{i + 1} · {w.over}.{w.ball}</span></li>
            ))}
          </ol>
        )}
      </section>
    </main>
  )
}
