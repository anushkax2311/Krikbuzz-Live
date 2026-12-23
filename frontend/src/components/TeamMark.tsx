import type { Team } from '../types/api'

/** A drawn crest from the team's code; no image files to load or break. */
export function TeamMark({ team, size = 44 }: { team?: Team; size?: number }) {
  const code = team?.code ?? '···'
  return (
    <svg width={size} height={size} viewBox="0 0 48 48" role="img" aria-label={team?.name ?? 'Team'}>
      <path d="M24 3 42 13v22L24 45 6 35V13Z" fill="#131815" stroke="#c6ff3d" strokeWidth="2" strokeLinejoin="round" />
      <text x="24" y="29.5" textAnchor="middle" fill="#f3f6ef" fontFamily="Barlow Condensed, sans-serif" fontWeight="700" fontSize="16" letterSpacing="0.5">
        {code}
      </text>
    </svg>
  )
}
