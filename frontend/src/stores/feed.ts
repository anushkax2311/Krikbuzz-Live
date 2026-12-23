import { create } from 'zustand'
import type { BallFrame } from '../types/api'

export type Link = 'connecting' | 'live' | 'reconnecting' | 'offline'
const KEEP = 300

interface Feed {
  balls: BallFrame[]
  lastSeq: number
  link: Link
  aiLines: Record<number, string>
  setLink: (link: Link) => void
  seed: (frames: BallFrame[]) => void
  add: (frame: BallFrame) => boolean
  setAiLine: (seq: number, text: string) => void
}

export const useFeed = create<Feed>((set, get) => ({
  balls: [],
  lastSeq: 0,
  link: 'connecting',
  aiLines: {},
  setLink: (link) => set({ link }),
  seed: (frames) => set({ balls: frames.slice(-KEEP), lastSeq: frames.at(-1)?.seq ?? 0 }),
  // Anything at or below lastSeq has been seen already, so a replayed or repeated frame changes nothing.
  add: (frame) => {
    if (frame.seq <= get().lastSeq) return false
    set((s) => ({ balls: [...s.balls, frame].slice(-KEEP), lastSeq: frame.seq }))
    return true
  },
  setAiLine: (seq, text) => set((s) => ({ aiLines: { ...s.aiLines, [seq]: text } })),
}))
