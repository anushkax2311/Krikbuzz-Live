# AI usage log

This file says plainly where AI was used, in the product and in building it.

## AI inside the product (Gemini)

| Feature | What Gemini does | What it never does | If Gemini is down |
|---|---|---|---|
| Chat moderation | Returns `{allowed, sentiment}` for a message that already passed local rules | Decide alone: local rules (blocklist, links, flood) run first | Chat stays open on local rules (`moderation_source=RULES`) |
| Ask the Match | Classifies the question's intent only when keyword routing cannot | Write the answer. Answers are built in Java from the scorecard | Keyword routing still answers the common questions |
| Live commentary | Rewrites the stored template line, in batches of 6, only while someone is watching | Add a fact. `Grounding` drops lines with unsupported numbers, wickets or boundaries, other squad names, or unknown capitalised words mid-sentence (a heuristic, not a proof) | The template line stays |
| Innings summary | Words the highlights | Invent them. A highlight is kept only if every number matches the computed facts | Facts-only summary |
| Fan Pulse mood | Chat sentiment label per message | Read reactions (those are counted directly) | Messages are counted as neutral |

Rules that hold everywhere: no LLM call on the ball path; 2.5 s timeout for user-facing calls, 10 s for background calls; the API key is read from the environment and is never in the source.

## Not AI (deliberately)

- Win probability and what-if are exact dynamic programming over the simulator's own ball probabilities, labelled as estimates. No model is guessing.
- Scoring, over totals, required rate, predictions and the leaderboard are plain Java.

## AI used to build the project

Claude (Anthropic) wrote most of the first draft of the code, tests and docs under my direction. I made these decisions: Spring Boot version, chat staying open when Gemini is down, scope and order of phases. Everything AI-written is listed in the test log with what was and was not actually run. I review and can explain each file before submission.
