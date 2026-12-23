# Requirement checklist

Statuses: NOT STARTED, IN PROGRESS, IMPLEMENTED, TESTED, DEPLOYED, VERIFIED

Frontend (landing, auth, match centre, predictions, leaderboard, chat, analytics, ask-the-match) builds and renders against a throwaway mock API; it has not met the real backend. Phase 1 to 6 code is written. Only the plain Java cricket rules and delivery logic have been run. The Spring code has **not been compiled or tested**.

## Phase 0

| Requirement | Status |
|---|---|
| Inspect repository | IMPLEMENTED |
| Architecture | IMPLEMENTED |
| Database schema | IMPLEMENTED |
| API contracts | IMPLEMENTED |
| Folder structure | IMPLEMENTED |
| WebSocket event schemas | IMPLEMENTED |
| ARCHITECTURE.md | IMPLEMENTED |
| Roadmap | IMPLEMENTED |
| README.md | IMPLEMENTED |
| .env.example | IMPLEMENTED |

## Auth and health

| Requirement | Status |
|---|---|
| GET /api/health | IMPLEMENTED |
| POST /api/auth/signup | IMPLEMENTED |
| POST /api/auth/login | IMPLEMENTED |
| BCrypt hashing | IMPLEMENTED |
| JWT auth and validation | IMPLEMENTED |
| Fan and Admin roles | IMPLEMENTED |
| Server-side authorization | IMPLEMENTED |
| Input validation | IMPLEMENTED |
| Duplicate email prevention | IMPLEMENTED |

## Matches and realtime

| Requirement | Status |
|---|---|
| GET /api/matches | IMPLEMENTED |
| GET /api/matches/{id}/balls?since | IMPLEMENTED |
| WS /ws?matchId&since | IMPLEMENTED |
| Ball frame shape | IMPLEMENTED |
| Increasing seq | IMPLEMENTED |
| Persist before broadcast | IMPLEMENTED |
| Replay on reconnect | IMPLEMENTED |
| Replay before live | IMPLEMENTED |
| Ordering | IMPLEMENTED |
| Duplicate connections and disconnects | IMPLEMENTED |
| No gaps or duplicates | IMPLEMENTED |
| Broadcast to all | IMPLEMENTED |
| Latency under 1 s | NOT STARTED |
| 50 clients | NOT STARTED |
| Redis Pub/Sub | IMPLEMENTED |
| Multi-instance safe | IMPLEMENTED |

## Simulator

| Requirement | Status |
|---|---|
| Demo match always live | IMPLEMENTED |
| Ball at least every 3 s | IMPLEMENTED |
| Runs indefinitely | IMPLEMENTED |
| Realistic scoring | IMPLEMENTED |
| Legal and illegal balls | IMPLEMENTED |
| Wides, no-balls, byes, leg-byes | TESTED |
| Wickets | TESTED |
| Strike rotation | TESTED |
| Over transitions | TESTED |
| Innings transitions | IMPLEMENTED |
| Accurate scorecard | IMPLEMENTED |
| Legal ball count | TESTED |
| Run rate | IMPLEMENTED |
| Persistent seq | IMPLEMENTED |
| Resumes after restart | IMPLEMENTED |
| POST simulate (admin only) | IMPLEMENTED |

## Predictions

| Requirement | Status |
|---|---|
| POST predictions | IMPLEMENTED |
| One per fan per innings per over | IMPLEMENTED |
| Locks at over start | IMPLEMENTED |
| Scored after over | IMPLEMENTED |
| 10 / 3 / 0 points | IMPLEMENTED |
| Duplicate prevention | IMPLEMENTED |
| Concurrency | IMPLEMENTED |
| GET leaderboard | IMPLEMENTED |

## Chat

| Requirement | Status |
|---|---|
| POST chat | IMPLEMENTED |
| Realtime messages | IMPLEMENTED |
| Persistence | IMPLEMENTED |
| 5 per 10 s limit | IMPLEMENTED |
| AI moderation | IMPLEMENTED |
| 422 on abuse | IMPLEMENTED |
| Rejected not broadcast | IMPLEMENTED |
| Spam and access control | IMPLEMENTED |

## AI

| Requirement | Status |
|---|---|
| POST ask | IMPLEMENTED |
| Answers from stored data | IMPLEMENTED |
| No invented statistics | IMPLEMENTED |
| Refuses unanswerable | IMPLEMENTED |
| Actual vs hypothetical | IMPLEMENTED |
| Commentary per ball | IMPLEMENTED |
| Ball data only | IMPLEMENTED |
| Non-blocking | IMPLEMENTED |
| Timeouts and rate limits | IMPLEMENTED |
| Fallback | IMPLEMENTED |
| Commentary stored | IMPLEMENTED |

## Enhancements

| Requirement | Status |
|---|---|
| Runs per over | IMPLEMENTED |
| Run-rate progression | IMPLEMENTED |
| Wickets timeline | IMPLEMENTED |
| Scoring distribution | IMPLEMENTED |
| Dot-ball % | IMPLEMENTED |
| Boundary % | IMPLEMENTED |
| Required vs current rate | IMPLEMENTED |
| Momentum chart | IMPLEMENTED |
| Reactions | IMPLEMENTED |
| Sentiment distribution | IMPLEMENTED |
| Reaction counts | IMPLEMENTED |
| Excitement visual | IMPLEMENTED |
| Win probability | IMPLEMENTED |
| What-if engine | IMPLEMENTED |
| Innings summary | IMPLEMENTED |

## Frontend pages

| Requirement | Status |
|---|---|
| Landing | IMPLEMENTED |
| Signup | IMPLEMENTED |
| Login | IMPLEMENTED |
| Live match centre | IMPLEMENTED |
| Commentary | IMPLEMENTED |
| Analytics | IMPLEMENTED |
| Predictions | IMPLEMENTED |
| Leaderboard | IMPLEMENTED |
| Chat | IMPLEMENTED |
| AI companion | IMPLEMENTED |
| Fan Pulse | IMPLEMENTED |
| What-if | IMPLEMENTED |
| Admin | IMPLEMENTED |
| Profile and settings | IMPLEMENTED |

## Frontend behaviour

| Requirement | Status |
|---|---|
| Animated scoreboard | IMPLEMENTED |
| Scorecard tabs | IMPLEMENTED |
| Chart tooltips | IMPLEMENTED |
| Prediction countdown and lock | NOT STARTED |
| Emoji reactions | IMPLEMENTED |
| Responsive navigation | IMPLEMENTED |
| Skeletons | IMPLEMENTED |
| Toasts | IMPLEMENTED |
| Empty and error states | IMPLEMENTED |
| Reconnect indicator | IMPLEMENTED |
| Expandable stats | NOT STARTED |
| Accessibility | NOT STARTED |
| Mobile to desktop layouts | NOT STARTED |

## Quality

| Requirement | Status |
|---|---|
| Flyway | IMPLEMENTED |
| DTOs only | IMPLEMENTED |
| Central error handling | IMPLEMENTED |
| No secrets committed | NOT STARTED |
| Logging | NOT STARTED |
| Unit tests | NOT STARTED |
| Integration tests | IN PROGRESS |
| Contract tests | IN PROGRESS |
| WebSocket tests | IMPLEMENTED |
| Load test | IMPLEMENTED |
| Decisions documented | NOT STARTED |

## Bonus

| Requirement | Status |
|---|---|
| PWA | NOT STARTED |
| Offline scorecard | NOT STARTED |
| Wicket push | NOT STARTED |
| Voice Ask | NOT STARTED |

## Deploy and submit

| Requirement | Status |
|---|---|
| Docker production | IMPLEMENTED |
| Backend | NOT STARTED |
| Database | NOT STARTED |
| Redis | NOT STARTED |
| Frontend | NOT STARTED |
| Incognito test | NOT STARTED |
| Production verification | NOT STARTED |
| AI usage log | IMPLEMENTED |
| Test logs | IMPLEMENTED |
| Git history | NOT STARTED |
| Public repository | NOT STARTED |
| Walkthrough prep | IN PROGRESS |
