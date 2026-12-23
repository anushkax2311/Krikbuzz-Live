import { useState } from 'react'
import type { InningsView, Team } from '../types/api'
import { Skeleton } from './Skeleton'

export function ScorecardTabs({ innings, teams, activeNumber }: { innings?: InningsView[]; teams: Team[]; activeNumber?: number }) {
  const [picked, setPicked] = useState<number | null>(null)
  if (!innings) return <Skeleton className="h-64" />
  if (innings.length === 0) return <p className="rounded-2xl border border-line p-6 text-mute">The first ball has not been bowled yet.</p>

  const shown = innings.find((i) => i.number === (picked ?? activeNumber ?? innings.at(-1)!.number)) ?? innings.at(-1)!
  const team = teams.find((t) => t.id === shown.battingTeamId)

  return (
    <section aria-label="Scorecard" className="rounded-3xl border border-line bg-turf">
      <div role="tablist" aria-label="Innings" className="flex gap-1 border-b border-line p-2">
        {innings.map((i) => {
          const selected = i.number === shown.number
          return (
            <button key={i.number} role="tab" aria-selected={selected} onClick={() => setPicked(i.number)}
              className={`rounded-xl px-4 py-2 text-sm font-medium ${selected ? 'bg-lime text-pitch' : 'text-chalk/80 hover:bg-line'}`}>
              {teams.find((t) => t.id === i.battingTeamId)?.code ?? `Innings ${i.number}`} {i.runs}/{i.wickets}
            </button>
          )
        })}
      </div>
      <div role="tabpanel" className="space-y-6 p-5">
        <p className="text-sm text-mute">{team?.name}, {shown.overs} overs, {shown.extras} extras{shown.completed ? ', innings complete' : ''}</p>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[26rem] text-left text-sm">
            <caption className="sr-only">Batting</caption>
            <thead className="text-mute"><tr>
              <th className="pb-2 font-medium">Batter</th>
              {['R', 'B', '4s', '6s', 'SR'].map((h) => <th key={h} className="pb-2 text-right font-medium">{h}</th>)}
            </tr></thead>
            <tbody>
              {shown.batting.map((b) => {
                const atCrease = !shown.completed && (b.playerId === shown.strikerId || b.playerId === shown.nonStrikerId)
                return (
                  <tr key={b.playerId} className="border-t border-line">
                    <td className="py-2">
                      <span className={atCrease ? 'text-lime' : ''}>{b.name}{b.playerId === shown.strikerId && !shown.completed ? ' *' : ''}</span>
                      <span className="ml-2 text-xs text-mute">{b.dismissal ? b.dismissal.toLowerCase().replace('_', ' ') : atCrease ? 'not out' : ''}</span>
                    </td>
                    <td className="num py-2 text-right text-lg font-semibold">{b.runs}</td>
                    <td className="num py-2 text-right">{b.balls}</td>
                    <td className="num py-2 text-right">{b.fours}</td>
                    <td className="num py-2 text-right">{b.sixes}</td>
                    <td className="num py-2 text-right text-mute">{b.strikeRate.toFixed(1)}</td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[26rem] text-left text-sm">
            <caption className="sr-only">Bowling</caption>
            <thead className="text-mute"><tr>
              <th className="pb-2 font-medium">Bowler</th>
              {['O', 'M', 'R', 'W', 'Econ'].map((h) => <th key={h} className="pb-2 text-right font-medium">{h}</th>)}
            </tr></thead>
            <tbody>
              {shown.bowling.map((b) => (
                <tr key={b.playerId} className="border-t border-line">
                  <td className={`py-2 ${b.playerId === shown.bowlerId && !shown.completed ? 'text-lime' : ''}`}>{b.name}</td>
                  <td className="num py-2 text-right">{b.overs}</td>
                  <td className="num py-2 text-right">{b.maidens}</td>
                  <td className="num py-2 text-right">{b.runs}</td>
                  <td className="num py-2 text-right text-lg font-semibold">{b.wickets}</td>
                  <td className="num py-2 text-right text-mute">{b.economy.toFixed(2)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  )
}
