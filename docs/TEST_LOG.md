# Test log (honest status)

Last updated 2026-12-26.

## Changes on 2026-12-26 (player names, commentary, safeguards, push, offline, voice)

| Checked | How | Result |
|---|---|---|
| Player matching, name grounding, request budget, circuit breaker, VAPID signature, push host allow-list | Plain `javac` and `java` | Pass |
| Frontend | `tsc` and `vite build` | Pass |
| Offline scorecard, summaries, alert button, policy, 390 px layout | Headless Chromium against a stand-in API (no WebSocket) | Pass |

**Not yet run:** `mvn verify` on the new backend code (Spring wiring, migration V7, push endpoints), a real push delivery, voice input, and Gemini calls. The results below are from before these changes.

## Backend run (author's machine, 2026-12-23, Windows, Java 23, Docker Testcontainers)

`mvn -B verify`: 51 tests, 50 passed, 1 failed. All API tests passed against real PostgreSQL 16 and Redis 7 containers, with Flyway applying all 6 migrations:

| Class | Tests | Result |
|---|---|---|
| AuthApiTest (incl. concurrent signup, tampered tokens, admin-only simulate) | 10 | Pass |
| SimulatorApiTest (gap-free seq under racing simulations, scorecard consistency) | 3 | Pass |
| BallSocketTest (real WebSocket) | 1 | Pass |
| PredictionApiTest | 3 | Pass |
| ChatApiTest | 3 | Pass |
| AskApiTest | 1 | Pass |
| FanPulseApiTest | 4 | Pass |
| WhatIfApiTest | 5 | Pass |
| Unit tests (rules, buckets, moderation, grounding, analytics, win model, pulse) | 17 | Pass |
| DeliveryTest | 2 | 1 failed, fixed (below) |

**The one failure was a bug in the test, not the product.** `cursorDeliversEverythingOnceWhileBallsAreStillBeingWritten` built its source with `CopyOnWriteArrayList.subList`, a live view that throws `ConcurrentModificationException` while the writer adds frames. `StreamCursor` correctly treats an exception as a dead client and closes. Reproduced in plain Java: original source delivered 50 to 850 of 5000 frames; a snapshot source delivered all 5000, in order, 3 runs of 3. The test now uses a snapshot. Re-run `mvn verify` to confirm; this log is not updated to green until it is.

The first-ever run showed every `AuthApiTest` test erroring with "ApplicationContext failure threshold exceeded", and the same class passed on re-run. Probable cause is the first Docker image pull (not confirmed; the first exception was not captured).

Expected log noise: `duplicate key value violates unique constraint "users_email_unique"` comes from the duplicate and concurrent signup tests.

Still not run: the WebSocket load script against the real app, the Gemini calls with a real key, the Docker image build, the Render deploy, the frontend against the real backend.

## What was actually run

| Area | How | Result |
|---|---|---|
| Cricket rules | 100,000 simulated innings, invariants plus 5 named rule cases (plain `javac`) | Pass; first-innings mean about 161 |
| Ball delivery (`StreamCursor`, `SerialTrigger`, `RecentFrames`) | 200 stress rounds, late joiners, 10% dropped wake-ups | No gaps or duplicates |
| Bucket scoring | 12 cases | Pass |
| Moderation local rules, limiter | Plain Java; Lua limiter against real Redis | Pass |
| AI grounding and question routing | 13 routing cases plus grounding checks | Pass |
| Analytics calculator | Dot %, boundary %, over totals, required rate | Pass |
| Win model | Probabilities sum to 1, monotonic, projected score 161.0 matches simulator mean | Pass |
| Pulse calculator | Empty and mixed-activity cases | Pass |
| Migrations V1 to V6 | Applied to PostgreSQL 16; unique indexes reject duplicates | Pass |
| WebSocket load script | Against a mock server; fails correctly when a ball is dropped | Pass (not against the real app) |
| Frontend | `tsc` strict, `vite build`; Playwright against a throwaway mock API for every page, including login guard, prediction lock, chat abuse and rate-limit toasts, no sideways scroll at 390 px | Pass |

## Not verified

Gemini calls with a real key, the Docker image, the Render deploy, the load script against the real app, and the frontend against the real backend.
