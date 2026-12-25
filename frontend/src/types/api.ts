export interface Team { id: number; code: string; name: string; logoKey: string }
export interface MatchSummary { id: string; home: Team; away: Team; status: string; cycle: number; innings: number }
export interface PlayerRef { id: number; name: string }
export interface BallFrame {
  type: 'ball'
  seq: number
  data: {
    cycle: number; innings: number; over: number; ball: number
    striker: PlayerRef; nonStriker: PlayerRef; bowler: PlayerRef
    runs: { bat: number; wide: number; noBall: number; bye: number; legBye: number; total: number }
    legal: boolean
    wicket: { type: string; player: PlayerRef } | null
    score: { runs: number; wickets: number; legalBalls: number; target: number | null }
    commentary: string
    createdAt: string
  }
}
export interface Batter { playerId: number; name: string; runs: number; balls: number; fours: number; sixes: number; strikeRate: number; dismissal: string | null }
export interface Bowler { playerId: number; name: string; overs: string; maidens: number; runs: number; wickets: number; economy: number }
export interface InningsView {
  number: number; battingTeamId: number; runs: number; wickets: number; legalBalls: number; overs: string
  extras: number; target: number | null; runRate: number; requiredRunRate: number | null; completed: boolean
  strikerId: number; nonStrikerId: number; bowlerId: number; batting: Batter[]; bowling: Bowler[]
}
export interface Summary {
  cycle: number; innings: number; source: 'AI' | 'TEMPLATE'
  content: { highlights: string[]; batting: string[]; bowling: string[]; turningPoints: string[] }
}
export interface Scorecard { matchId: string; cycle: number; innings: InningsView[] }
export interface User { id: number; email: string; name: string; role: 'FAN' | 'ADMIN' }
export interface AuthResponse { token: string; user: User }
export interface Problem { status: number; detail?: string; errors?: Record<string, string> }
export interface PredictionView { id: number; cycle: number; innings: number; over: number; bucket: string; status: 'OPEN' | 'SCORED' | 'VOID'; points: number }
export interface LeaderboardEntry { rank: number; userId: number; name: string; points: number; exact: number; scored: number }
export interface ChatMessage { id: number; userId: number; name: string; text: string; sentiment: string; createdAt: string }
export interface OverStat { over: number; runs: number; wickets: number; cumulativeRuns: number; runRate: number; momentum: number; requiredRate: number | null }
export interface Analytics {
  innings: number; target: number | null; legalBalls: number; overs: OverStat[]
  wickets: { over: number; ball: number; type: string; batter: string; score: number }[]
  distribution: Record<string, number>; dotBallPct: number; boundaryPct: number
}
export interface WinProbability {
  label: string; model: string; innings: number; battingTeamId: number; bowlingTeamId: number
  battingWinPct: number; bowlingWinPct: number; projectedScore: number | null; explanation: string
  inputs: { runs: number; wickets: number; oversBowled: string; oversRemaining: string; currentRunRate: number; requiredRunRate: number | null; target: number | null }
}
export interface Snapshot { runs: number; wickets: number; overs: string; battingWinPct: number; projectedScore: number | null }
export interface WhatIfResult { hypothetical: boolean; disclaimer: string; scenario: string; actual: Snapshot; ifThisHappens: Snapshot }
export type WhatIfRequest = { type: 'RUNS'; overs: number; runs: number } | { type: 'WICKETS'; wickets: number }
export type ReactionType = 'FIRE' | 'CLAP' | 'WOW' | 'LAUGH' | 'SAD' | 'ANGRY'
export interface Pulse {
  windowMinutes: number; totalReactions: number; reactionsLastMinute: number
  reactions: Record<ReactionType, number>
  sentiment: { positive: number; neutral: number; negative: number }
  perMinute: { minute: string; count: number }[]
}
