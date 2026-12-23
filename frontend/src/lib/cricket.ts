import type { BallFrame } from '../types/api'

export const oversText = (legalBalls: number) => `${Math.floor(legalBalls / 6)}.${legalBalls % 6}`
export const runRate = (runs: number, legalBalls: number) => (legalBalls === 0 ? 0 : (runs * 6) / legalBalls)

/** What to print inside a ball marker, and how to colour it. */
export function ballMark(frame: BallFrame): { label: string; tone: 'dot' | 'run' | 'four' | 'six' | 'wicket' | 'extra' } {
  const { runs, wicket } = frame.data
  if (wicket) return { label: 'W', tone: 'wicket' }
  if (runs.wide) return { label: runs.wide > 1 ? `${runs.wide}wd` : 'wd', tone: 'extra' }
  if (runs.noBall) return { label: runs.total > 1 ? `${runs.total}nb` : 'nb', tone: 'extra' }
  if (runs.bye || runs.legBye) return { label: `${runs.bye + runs.legBye}${runs.bye ? 'b' : 'lb'}`, tone: 'extra' }
  if (runs.bat === 6) return { label: '6', tone: 'six' }
  if (runs.bat === 4) return { label: '4', tone: 'four' }
  return runs.bat === 0 ? { label: '', tone: 'dot' } : { label: String(runs.bat), tone: 'run' }
}
