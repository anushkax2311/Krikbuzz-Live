import { useFeed, type Link } from '../stores/feed'

const copy: Record<Link, { text: string; dot: string }> = {
  connecting: { text: 'Connecting', dot: 'bg-mute' },
  live: { text: 'Live', dot: 'bg-lime animate-pulse' },
  reconnecting: { text: 'Reconnecting', dot: 'bg-wicket animate-pulse' },
  offline: { text: 'Offline, retrying', dot: 'bg-wicket' },
}

export function ConnectionBadge() {
  const link = useFeed((s) => s.link)
  return (
    <span role="status" aria-live="polite" className="inline-flex items-center gap-2 rounded-full border border-line px-3 py-1 text-sm text-chalk">
      <span className={`h-2 w-2 rounded-full ${copy[link].dot}`} />
      {copy[link].text}
    </span>
  )
}
