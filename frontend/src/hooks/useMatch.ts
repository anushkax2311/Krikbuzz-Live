import { useQuery } from '@tanstack/react-query'
import { useEffect, useRef } from 'react'
import { api } from '../lib/api'
import { useFeed } from '../stores/feed'

/** Match, teams and the scorecard. The scorecard is refetched (at most once a second) as balls arrive. */
export function useMatch(matchId: string) {
  const matches = useQuery({ queryKey: ['matches'], queryFn: api.matches, staleTime: 60_000 })
  const scorecard = useQuery({ queryKey: ['scorecard', matchId], queryFn: () => api.scorecard(matchId) })
  const lastSeq = useFeed((s) => s.lastSeq)
  const refetch = scorecard.refetch
  const timer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined)

  useEffect(() => {
    if (lastSeq === 0) return
    clearTimeout(timer.current)
    timer.current = setTimeout(() => { void refetch() }, 300)
    return () => clearTimeout(timer.current)
  }, [lastSeq, refetch])

  return { match: matches.data?.find((m) => m.id === matchId), scorecard: scorecard.data, error: matches.error ?? scorecard.error, reload: () => { void matches.refetch(); void scorecard.refetch() } }
}
