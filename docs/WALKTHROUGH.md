# Walkthrough notes (what to say, and where the code is)

## 60-second story
Postgres is the source of truth. One simulator writes a gap-free ball sequence. Everything realtime is "send me everything after my cursor", so reconnecting and live delivery are the same code. AI is added around that path, never on it.

## Five files to know cold

1. **`scoreboard/rules/CricketRules.java`** (81 lines). Pure Java, no Spring. Legal ball vs wide/no-ball, over ends after 6 legal balls, strike rotation, wicket handling, innings end. Unit-testable because it has no I/O.
2. **`simulator/MatchEngine.java`** (88 lines). Bowls one ball inside one transaction: lock the match row, generate a delivery, apply the rules, write the ball with the next `seq`, settle predictions, schedule `next_ball_at`. Publishes `BallRecorded` only after commit.
   - Why multi-instance safe: `MatchRepository` selects the match `FOR UPDATE SKIP LOCKED` where `next_ball_at <= now`. A second instance skips it.
3. **`websocket/StreamCursor.java`** (66 lines). Holds a client's position. `drain()` sends everything after it in a loop. A failed send closes the cursor; the client reconnects with `since=<last seq>`.
4. **`websocket/SerialTrigger.java`** (40 lines). An atomic counter that guarantees a wake-up arriving during a drain triggers another pass. That is how no signal is lost without running two drains at once.
5. **`prediction/PredictionService.place`**. Takes a shared lock on the match row, checks the over has not begun, then saves. A ball cannot be written between the check and the save, so "locks when the over begins" has no race.

## Questions to expect

- **Why not push the ball itself through Redis?** Redis only says "something new". Clients read the rows, so a missed message costs at most one second (safety poll), never a wrong or missing ball.
- **How do you avoid gaps in `seq`?** The sequence is assigned inside the locked ball transaction, not by a DB sequence (which skips on rollback).
- **What if Gemini is down?** Chat moderation falls back to local rules; commentary keeps template lines; Ask still answers from the scorecard.
- **Is the win probability real?** Exact dynamic programming over the simulator's own outcome probabilities. It is labelled an estimate.
- **Roles?** Never read from a request. The admin is created from `ADMIN_EMAIL` and `ADMIN_PASSWORD` environment variables.

## Be ready to say

The backend tests are written but were not run until CI or a local `mvn verify`. Say it first; do not let a judge find it.
