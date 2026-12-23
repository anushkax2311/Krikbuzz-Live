# Roadmap

Each phase ends with passing tests, an updated checklist, a file-by-file explanation and your sign-off.

| Phase | Scope | Done when |
|---|---|---|
| 0 | Architecture and planning | You approve ARCHITECTURE.md |
| 1 | Backend foundation: project, Flyway, auth, JWT, roles, health, errors | Auth and contract tests pass |
| 2 | Cricket domain, rules engine, simulator, sequence numbers | Rules tests pass; restart resumes |
| 3 | WebSocket, replay, Redis, Dockerfile, early deploy | Contiguous-seq test and 50-client load test pass |
| 4 | Predictions and leaderboard | Concurrency tests pass |
| 5 | Chat, rate limit, moderation | 422 and 429 tests pass |
| 6 | Commentary, Ask, summaries | Works with Gemini disabled and enabled |
| 7 | Frontend foundation, design system, auth, landing | Responsive and keyboard checks |
| 8 | Live match centre and commentary page | Reconnect verified in browser |
| 9 | Predictions, leaderboard, chat, companion, analytics, pulse, probability, what-if, admin, profile | Each page works against the real API |
| 10 | PWA, offline scorecard, push, voice | Only after all mandatory items are verified |
| 11 | Testing, security, deployment | Verified on the live URL in incognito |
| 12 | Submission material | README, AI log, test logs, walkthrough |

Suggested order change for later approval: build a plain live scoreboard right after Phase 3, so the realtime path is visible on the deployment early.

## Five-day plan (submission about 26 December)

| Day | Phases | Checkpoint |
|---|---|---|
| 22 Dec | 1, 2 | Demo match scoring in the database |
| 23 Dec | 3, early deploy | `/ws` live on Render |
| 24 Dec | 4, 5, 6 | All mandatory APIs |
| 25 Dec | 7, 8, core of 9 | Usable live UI |
| 26 Dec | 11, 12 | Verified deployment and submission |

Cut in this order if time runs short: Phase 10, voice and push first; then what-if, Fan Pulse, extra analytics. Mandatory APIs are never cut.
