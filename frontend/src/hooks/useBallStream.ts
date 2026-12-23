import { useEffect } from 'react'
import { api, socketUrl } from '../lib/api'
import { useFeed } from '../stores/feed'
import type { BallFrame } from '../types/api'

const HISTORY = 60

/**
 * Loads the latest balls over REST, then follows /ws from the last sequence number.
 * On any disconnect it reconnects with backoff and asks only for what it missed.
 */
export function useBallStream(matchId: string) {
  useEffect(() => {
    const feed = useFeed.getState()
    let socket: WebSocket | null = null
    let timer: ReturnType<typeof setTimeout> | undefined
    let attempt = 0
    let stopped = false

    const connect = () => {
      if (stopped) return
      feed.setLink(attempt === 0 ? 'connecting' : 'reconnecting')
      socket = new WebSocket(`${socketUrl('/ws')}?matchId=${encodeURIComponent(matchId)}&since=${useFeed.getState().lastSeq}`)
      socket.onopen = () => { attempt = 0; feed.setLink('live') }
      socket.onmessage = (event) => {
        const frame = JSON.parse(event.data) as BallFrame
        if (frame.type === 'ball') useFeed.getState().add(frame)
      }
      socket.onclose = () => {
        if (stopped) return
        feed.setLink(attempt > 2 ? 'offline' : 'reconnecting')
        // Exponential backoff with jitter, capped at 15 s, so many clients do not reconnect in lockstep.
        const delay = Math.min(15000, 500 * 2 ** attempt) * (0.7 + Math.random() * 0.6)
        attempt += 1
        timer = setTimeout(connect, delay)
      }
    }

    api.tail(matchId, HISTORY)
      .then((frames) => { if (!stopped) { feed.seed(frames); connect() } })
      .catch(() => { if (!stopped) { feed.setLink('offline'); timer = setTimeout(() => window.location.reload(), 15000) } })

    return () => { stopped = true; clearTimeout(timer); socket?.close() }
  }, [matchId])
}
