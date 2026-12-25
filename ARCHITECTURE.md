# Krikbuzz Live: Architecture

*Every Ball Has a Brain.*

## 2. Shape of the system
A modular monolith. One deployable Spring Boot app, one PostgreSQL, one Redis, one static React app.

```mermaid
flowchart LR
  UI[React app] -- REST + JWT --> API[Spring Boot]
  API -- WebSocket --> UI
  SIM[Simulator] --> PG[(PostgreSQL<br/>source of truth)]
  SIM -- after commit --> RD[(Redis Pub/Sub<br/>wake-up signal)]
  RD --> HUB[WebSocket hub]
  PG --> HUB
  HUB --> API
  API --> PG
  SIM -- after commit, async --> AI[AI worker] --> GEM[Gemini]
  AI --> PG
```
(The simulator, hub and AI worker are modules inside the one Spring Boot process.)

### Module rules
- Each feature has one package under `com.krikbuzz` (controller, service, entities and repository together); classes are package-private unless another module needs them.
- A module calls another only through its service interface or a domain event, never its repository.
- Controllers validate and delegate. Entities never leave the service layer.
- `ball` publishes `BallRecorded` after commit; predictions, AI, analytics and websocket listen to it.

## 3. Key decisions

| # | Decision | Why | Trade-off |
|---|---|---|---|
| D1 | PostgreSQL is the only source of truth; Redis messages only say "there is something new" | Pub/Sub is at-most-once and can be lost | One extra read per new ball |
| D2 | A row lock on the match serialises ball writes | Gap-free, ordered `seq` without a separate sequencer | One writer per match, which cricket has anyway |
| D3 | Replay and live delivery are the same code path (a per-connection cursor) | No hand-over moment where events can be lost or doubled | Slightly more logic than a plain broadcast |
| D4 | `/ws` carries only `ball` frames; everything else uses `/ws/events` | Keeps the mandated contract exact | Clients open two sockets |
| D5 | The LLM is never on the ball path | A slow or failed Gemini call cannot delay scoring | AI text arrives shortly after the ball |
| D6 | The LLM never writes SQL or supplies statistics | Prevents invented numbers and injection | Ask the Match covers a fixed set of question types |
| D7 | No Kafka, no microservices | Not needed at this scale; easier to explain | Redis gives no durable queue (D1 covers it) |

## 4. Spring Boot version
**Decided:** 4.1.4, the newest patch of the supported 4.1 line (released 17 December 2026). The brief says 3.x, but open-source support for 3.x ended in June 2026. This brings Spring Security 7 and Jackson 3 (`tools.jackson` packages).

## 5. Database schema

All timestamps are `timestamptz`. Ids are `bigint` identity unless noted.

| Table | Main columns | Constraints and indexes |
|---|---|---|
| users | email, password_hash, name, role | unique(lower(email)); role in (FAN, ADMIN) |
| teams | code, name, logo_key | unique(code) |
| players | team_id, name, batting_order, bowls | FK teams |
| matches | id `varchar` (e.g. `demo`), home_team_id, away_team_id, status, cycle, current_innings, last_seq, next_ball_at, sim_seed | one row per match; this is the lock row |
| innings | match_id, cycle, number, batting_team_id, runs, wickets, legal_balls, target, striker_id, non_striker_id, bowler_id, status | unique(match_id, cycle, number) |
| balls | match_id, innings_id, seq, over_no, ball_in_over, striker_id, non_striker_id, bowler_id, bat_runs, wide_runs, noball_runs, bye_runs, legbye_runs, is_legal, wicket_type, dismissed_id, score_runs, score_wickets, template_text | **unique(match_id, seq)**; index(innings_id, over_no) |
| batting_cards | innings_id, player_id, runs, balls, fours, sixes, dismissal | id, unique(innings_id, player_id) |
| bowling_cards | innings_id, player_id, legal_balls, runs_conceded, wickets, maidens | id, unique(innings_id, player_id) |
| commentary | ball_id, match_id, seq, text (AI lines only) | PK ball_id, unique(match_id, seq) |
| predictions | user_id, match_id, cycle, innings_no, over_no, bucket, status (OPEN, SCORED, VOID), points | **unique(user_id, match_id, cycle, innings_no, over_no)** |
| chat_messages | match_id, user_id, text, sentiment, moderation_source | index(match_id, id desc) |
| reactions | match_id, user_id, ball_seq, type | index(match_id, created_at) |
| innings_summaries | innings_id, content `jsonb`, source | unique(innings_id) |

Relationships: team 1-N players; match 1-N innings 1-N balls; ball 1-0..1 commentary; user 1-N predictions, chat messages, reactions.

The leaderboard is a query (`SUM(points)` grouped by user), so it cannot drift from the predictions.

### The `demo` match loops
It runs forever, so each completed T20 starts a new `cycle`. `seq` keeps increasing across cycles, and predictions include `cycle`, so "innings 1, over 5" of the next game is a new prediction.

### Retention
At one ball every 2 to 2.5 s the demo writes up to about 43,000 balls a day. Balls and commentary of cycles older than 2 h (`BALL_RETENTION_HOURS`) are pruned, which keeps `since=0` small enough for a small server. `since=0` therefore means "from the oldest retained ball". Predictions and chat are kept.

## 6. Ball pipeline and simulator

Every 2 s plus polling delay of up to 0.5 s (the requirement is at most 3 s), one transaction:

1. `SELECT ... FROM matches WHERE id = ? AND next_ball_at <= now() FOR UPDATE SKIP LOCKED`
2. Generate the delivery from the current innings state.
3. Apply cricket rules (a pure Java class, unit tested with no database).
4. Insert the ball with `seq = last_seq + 1`; update innings, cards and match.
5. Settle predictions if the over ended.
6. Commit. **Then** publish `{matchId, seq}` to Redis and hand the ball to the AI worker.

- **Restart safety:** all state is in the database; the next tick continues from it.
- **Several instances:** the row lock plus `next_ball_at` allows one ball per interval, with no leader election.
- **Rules covered:** wides and no-balls add a run and are not legal balls; byes and leg-byes are not charged to the bowler; strike rotates on odd runs run and at the end of an over; innings ends at 10 wickets, 120 legal balls or target reached; a bowler cannot bowl consecutive overs and is capped at 4; a no-ball gives a free hit.
- **Simplification:** the batter on strike is always the one dismissed, including run outs.
- Each element of the REST `balls` array has the same `{type, seq, data}` shape as a WebSocket frame.

## 7. Realtime delivery and reconnection

Each `/ws` connection holds a `cursor` (last seq sent), starting at `since`.

```
on connect:           cursor = since; register; drain()
on Redis wake-up:     for each local connection of that match: drain()
every 1 s (safety):   read matches.last_seq once; drain() anyone behind

drain():
  if another drain is running for this connection: mark dirty; return
  repeat
     balls = next 500 with seq > cursor, ascending
     for b in balls: send(b); cursor = b.seq
  until balls is empty and not dirty
```

Why this meets the requirements:
- **No gap, no duplicate:** the only way to send is "the next seq after my cursor". Replay turns into live delivery when the query runs dry.
- **Order:** one drain per connection, ascending query, and commits are serialised (D2), so a lower seq can never appear after a higher one.
- **Lost Redis message:** the 1 s check catches it.
- **Cost:** a small per-instance cache of recent balls serves live drains, so 50 clients do not mean 50 queries per ball. It is a cache only; a miss reads the database.
- **No lost wake-up:** `SerialTrigger` counts requests atomically, so one arriving as a drain finishes causes another pass.
- The instance that wrote the ball also wakes its own clients directly, so they do not depend on Redis.
- **Slow or dead clients:** bounded send buffer and send timeout; the socket is closed and the client resumes with `since=lastSeq`. Ping every 25 s.
- **Duplicate connections:** each is independent; connections are capped per IP, set high enough for the 50-client test.
- **Client side:** ignore any `seq <= lastSeq`; reconnect with exponential backoff and jitter.

## 8. API contract

Mandated paths and shapes are unchanged. Items marked + are additions.

| Method and path | Auth | Success | Errors |
|---|---|---|---|
| GET /api/health | none | 200 `{"status":"ok"}` | |
| POST /api/auth/signup | none | 201 `{token,user}` | 400, 409 duplicate email |
| POST /api/auth/login | none | 200 `{token,user}` | 400, 401 |
| GET /api/matches | none | 200 array of match summaries | |
| GET /api/matches/{id}/balls?since={seq} | none | 200 `{"balls":[]}`; optional `tail=N` (1 to 500) returns only the latest N | 400, 404 |
| POST /api/matches/{id}/simulate | ADMIN | 200 `{fromSeq,toSeq}`; optional body `{"balls":1..36}` | 401, 403, 404 |
| POST /api/matches/{id}/predictions | user | 201 prediction | 400, 401, 409 duplicate or locked |
| GET /api/matches/{id}/leaderboard | none | 200 ranked entries (top 50) | 404 |
| + GET /api/matches/{id}/predictions | user | 200 own latest 50 | 401, 404 |
| POST /api/matches/{id}/chat | user | 201 message | 401, 422 blocked, 429 |
| POST /api/matches/{id}/ask | user | 200 `{"answer":"..."}` | 400, 401, 429 |
| + GET /api/matches/{id}/scorecard | none | 200 | 404 |
| + GET /api/matches/{id}/chat | none | 200 recent messages | 404 |
| + GET /api/matches/{id}/analytics?innings= | none | 200 per-over runs, run rate, momentum, required rate, wickets, distribution, dot and boundary % (current innings by default) | 400, 404 |
| + POST /api/matches/{id}/reactions | user | 201; body `{"type":"FIRE"}` (FIRE, CLAP, WOW, LAUGH, SAD, ANGRY) | 400, 401, 429 (30 per minute) |
| + GET /api/matches/{id}/pulse | none | 200 reaction counts, mood split, per-minute activity (last 10 min) | 404 |
| + GET /api/matches/{id}/win-probability | none | 200, labelled estimate, with inputs and a plain explanation | 404, 409 not started |
| + POST /api/matches/{id}/what-if | user | 200, `hypothetical: true`; body `{"type":"RUNS","overs":3,"runs":30}` or `{"type":"WICKETS","wickets":2}` | 400, 401, 409, 429 |
| + GET /api/matches/{id}/summaries | none | 200 | 404 |
| + GET /api/matches/{id}/commentary?limit= | none | 200 | 400, 404 |
| + GET, PATCH /api/users/me | user | 200 | 401 |

`user` is `{id,email,name,role}`. Errors use RFC 9457 `application/problem+json`.

### WebSocket events
`/ws?matchId=demo&since=0` (public, read-only):
```json
{"type":"ball","seq":1,"data":{
  "cycle":1,"innings":1,"over":1,"ball":1,
  "striker":{"id":1,"name":"..."},"nonStriker":{"id":2,"name":"..."},"bowler":{"id":12,"name":"..."},
  "runs":{"bat":4,"wide":0,"noBall":0,"bye":0,"legBye":0,"total":4},
  "legal":true,"wicket":null,
  "score":{"runs":4,"wickets":0,"legalBalls":1,"target":null},
  "commentary":"Template line","createdAt":"2026-01-01T00:00:00Z"}}
```
`/ws/events?matchId=demo`: `{"type":T,"data":{}}` with T in `commentary`, `chat`, `reaction`, `prediction`, `leaderboard`, `summary`, `status`. These have no ball `seq`; after a reconnect the client refetches them over REST.

## 9. Predictions
- `over` is 1-based. Buckets count all runs in the over, extras included.
- Only an over that has not started, in the current cycle, can be predicted. An over starts with its first delivery, legal or not.
- **Lock race:** the prediction transaction takes `FOR SHARE` on the match row, which conflicts with the simulator's `FOR UPDATE`, then checks the over has not started. Shared locks are brief; under very heavy prediction traffic they could delay a ball tick, which the load test should watch.
- **Duplicates:** the unique constraint is the guard; a violation becomes 409.
- **Scoring:** exact 10, adjacent 3, else 0 (0-5 and 11+ are not adjacent). Settlement updates only `OPEN` rows, so it cannot score twice.
- If an innings ends mid-over, score the runs made. If the over never starts, the prediction is VOID.

## 10. Chat and Fan Pulse
1. Authenticate, validate length (1 to 280).
2. Rate limit: Redis sliding window in one Lua script, 5 per 10 s per user (per-instance fallback if Redis is down). Blocked attempts count. Rejected messages are not stored.
3. Local rules (abuse list, repeated text, links).
4. Gemini moderation with a 2.5 s timeout, returning `{allowed, sentiment}`. A refusal by Gemini's own safety filter counts as blocked.
5. Blocked: 422 and nothing broadcast. Allowed: persist, then broadcast.

**Decided:** if Gemini is unavailable, chat continues on local rules alone and the row records `moderation_source = RULES`. Chat is never blocked just because Gemini is down.

Fan Pulse counts only real reactions and chat sentiment from the last 10 minutes; reactions map to positive, neutral or negative. With no activity every number is zero and the page shows an empty state. The chat module exposes only sentiment counts (`ChatStats`), never message text.

## 11. AI services

### Quota is the main constraint
One ball every 2 to 2.5 s is up to 30 a minute, about 43,000 a day. One Gemini call per ball is not realistic on a free key. So:
- Every ball gets a template line at write time, at no cost. This is also the fallback.
- AI lines are generated in batches of one over per call, and only while someone is watching.
- A per-minute request budget (`GEMINI_REQUESTS_PER_MINUTE`, default 12) reserves a third for moderation and Ask.
- Timeouts, plus a circuit breaker that opens for 60 s after three failures, switch to the fallbacks.

Model: `gemini-3.5-flash-lite` (stable), set by `GEMINI_MODEL`. Actual free limits must be read from your AI Studio project.

### Ask the Match
1. A keyword router recognises common questions and player names without an AI call.
2. Anything else is classified by Gemini into the same fixed list of intents.
3. Java builds the answer from stored values. The model never writes the answer, so it cannot invent a statistic.
4. Other matches, history and predictions are refused; "what if" questions are sent to the what-if tool.

### Commentary and summaries
Every ball gets a line immediately (template). AI lines then replace them in background batches of 6 to 12 while anyone is watching, catching up at most 60 balls, and are stored on the ball so replay shows them. Balls nobody watched, or that the quota did not cover, keep the template. A line is discarded if it claims a wicket, boundary or number the ball does not have, names another squad member, or has an unknown capitalised word mid-sentence (a heuristic for invented names). Summary highlights may be worded by Gemini and pass the same number check; batting, bowling and turning points are computed in Java.

## 12. Win probability and what-if
An exact dynamic-programming model over (balls left, wickets lost, runs needed), using per-ball outcome probabilities equal to the simulator's own. In the second innings it looks the answer up; in the first it spreads the probability of every final score and weighs each by the chance the other side then chases it down. It is deterministic and explainable, and it is labelled an estimate. What-if copies the current state, applies the hypothesis in memory and runs the same model. It has no write access. Because the demo is simulated with similar probabilities, the model's accuracy there says nothing about real matches.

## 13. Security
- BCrypt (strength 12), password 8 to 72 bytes. Role is never read from a request.
- Short-lived HS256 JWT (1 h), secret from the environment, at least 32 bytes. No refresh tokens in v1.
- Admin is bootstrapped from environment variables.
- CORS and WebSocket origin allow-list. Rate limits: login 10 a minute per account, signup 100 a minute per address, plus the AI endpoints.
- Chat and questions are treated as untrusted data in prompts.
- The token is kept in browser storage: simple, but exposed to XSS, so no raw HTML rendering, and the production build adds a Content-Security-Policy.
- Push subscriptions are accepted only for known browser push services, so they cannot be used to make the server call arbitrary URLs.

## Offline and notifications
- The service worker caches the app shell and the public scorecard requests (network first), so the last scorecard opens without a connection. Nothing personal is cached.
- Wicket alerts use Web Push with no payload: the server signs a VAPID request, and the service worker fetches the latest wicket. At most one alert a minute. Keys are generated on first start and stored in PostgreSQL.
- Voice "Ask the match" uses the browser's speech recognition and speech synthesis; browsers without it show the text box only.

## What breaks first at 100,000 fans
One instance holds every socket, so memory, file handles and outbound bandwidth run out first (the events channel is capped at 2,000). Next steps: more instances behind a load balancer (the Redis wake-up already supports this), REST replay served from a cache or CDN, and fewer database reads for scorecards.

## 14. Deployment

| Part | Host | Notes |
|---|---|---|
| Backend (Docker) | Render free web service | Sleeps after 15 min without inbound traffic, so an external uptime ping every 10 min is needed |
| PostgreSQL | Render free Postgres | 1 GB, **expires 30 days after creation** |
| Redis | Render free Key Value | In-memory; fine, since it holds no truth |
| Frontend | Render static site or Vercel | |

Ruled out for an always-on simulator:
- **Neon free:** 100 CU-hours a month is about 400 h at 0.25 CU; a month of constant writes needs about 720 h.
- **Upstash free:** 500K commands a month; publishing every ball alone would be about 1 million.

Risks: the free backend instance is small, so deploy a skeleton early (end of Phase 3) and load test there. Create the database close to the evaluation window. If the evaluation lasts beyond 30 days, move to a paid database.

## 15. Testing
- Unit: cricket rules, scoring, buckets, probability model.
- Testcontainers: migrations, sequence under concurrency, duplicate predictions, lock race.
- Contract: every mandated path, status and JSON shape.
- WebSocket: replay while balls are being written; assert seq is contiguous.
- Load: `load-test/ws-load.mjs`, 50 clients, p95 from ball creation to receipt under 1 s.

## Sources
- Spring Boot 4.1.4: https://spring.io/blog/2026/12/17/spring-boot-4-1-4-available-now/
- Spring Boot support dates: https://www.danvega.dev/blog/spring-boot-end-of-life
- Gemini models: https://ai.google.dev/gemini-api/docs/models
- Render free tier: https://render.com/docs/free
- Neon free plan: https://neon.com/faqs/free-plan-limits-and-quotas
- Upstash pricing: https://upstash.com/docs/redis/overall/pricing
