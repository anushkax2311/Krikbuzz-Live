import { useEffect } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { socketUrl } from '../lib/api'
import { useChat } from '../stores/chat'
import { useFeed } from '../stores/feed'

/** Listens for AI commentary rewrites. Best effort: a missed one just leaves the template line. */
export function useEventStream(matchId: string) {
  const queryClient = useQueryClient()
  useEffect(() => {
    let last = 0
    let socket: WebSocket | null = null
    let timer: ReturnType<typeof setTimeout> | undefined
    let stopped = false
    const open = () => {
      socket = new WebSocket(`${socketUrl('/ws/events')}?matchId=${encodeURIComponent(matchId)}`)
      socket.onmessage = (event) => {
        const message = JSON.parse(event.data)
        if (message.type === 'chat') useChat.getState().add(message.data)
        if (message.type === 'reaction' || message.type === 'chat') {
          // Refresh the pulse at most every 1.5 s, however fast reactions arrive.
          if (Date.now() - last > 1500) { last = Date.now(); void queryClient.invalidateQueries({ queryKey: ['pulse'] }) }
        }
        if (message.type === 'summary') void queryClient.invalidateQueries({ queryKey: ['summaries', matchId] })
        if (message.type === 'commentary') useFeed.getState().setAiLine(message.data.seq, message.data.text)
      }
      socket.onclose = () => { if (!stopped) timer = setTimeout(open, 5000) }
    }
    open()
    return () => { stopped = true; clearTimeout(timer); socket?.close() }
  }, [matchId, queryClient])
}
