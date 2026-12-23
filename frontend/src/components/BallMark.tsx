import { ballMark } from '../lib/cricket'
import type { BallFrame } from '../types/api'

const tones = {
  dot: 'border-line text-mute',
  run: 'border-mute/60 text-chalk',
  four: 'border-lime bg-lime/15 text-lime',
  six: 'border-lime bg-lime text-pitch',
  wicket: 'border-wicket bg-wicket text-pitch',
  extra: 'border-mute/60 border-dashed text-mute',
} as const

export function BallMark({ frame, size = 'md' }: { frame: BallFrame; size?: 'sm' | 'md' }) {
  const { label, tone } = ballMark(frame)
  const dim = size === 'md' ? 'h-10 w-10 text-lg' : 'h-7 w-7 text-xs'
  return (
    <span
      role="img"
      aria-label={`Ball ${frame.data.over}.${frame.data.ball}: ${frame.data.commentary}`}
      className={`num inline-flex shrink-0 items-center justify-center rounded-full border-2 font-semibold ${dim} ${tones[tone]}`}
    >
      {tone === 'dot' ? <span className="h-1.5 w-1.5 rounded-full bg-mute/60" /> : label}
    </span>
  )
}
