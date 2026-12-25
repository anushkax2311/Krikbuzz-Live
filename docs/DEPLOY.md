# Deploy guide (Render)

Do this only after `mvn verify` or the GitHub Actions run is green. Deploying an unbuilt backend wastes the time you have.

## 1. Backend, database and Redis
1. Push the repo to GitHub (public, per the challenge rules).
2. Render > New > Blueprint > pick the repository. It reads `render.yaml` and creates the web service, Postgres and Key Value (Redis).
3. When prompted, set the values marked `sync: false`:
   - `ADMIN_EMAIL`, `ADMIN_PASSWORD`: the only way an admin account is created. Use a strong password.
   - `GEMINI_API_KEY`: from Google AI Studio. Type it into Render only. Never paste it into chat, a file or a commit.
   - `ALLOWED_ORIGINS`: your frontend's exact URL, for example `https://krikbuzz.vercel.app`, with no trailing slash. Set it after step 2 and redeploy.
4. `JWT_SECRET` and the database variables are filled in automatically.
5. Open `https://<service>.onrender.com/api/health`. Expect `{"status":"ok"}`. The first start can take a few minutes; Flyway creates the tables.

## 2. Frontend
- Vercel or a Render static site, root `frontend`, build `npm run build`, output `dist`.
- Set `VITE_API_BASE_URL` to the backend URL (https, no trailing slash). The WebSocket address is derived from it (`wss://`).
- Single-page app: add a rewrite of all paths to `/index.html`, or `/match` will 404 on refresh.

## 3. Keep it awake and alive
- Free Render web services sleep after 15 minutes without traffic. Add an uptime monitor (for example UptimeRobot) on `/api/health` every 5 to 10 minutes.
- Free Render Postgres expires 30 days after creation. Create it close to the evaluation window.
- The demo match restarts on its own cycle, so it is always live. Finished games older than 2 hours are pruned.

## 4. Verify in a private window (record the results in docs/TEST_LOG.md)
1. The landing page shows a moving scoreboard within a few seconds.
2. Sign up, then log in again.
3. Make a prediction. It saves, then locks when the over starts.
4. Send chat messages: a sixth message within 10 seconds is refused (429); an abusive message is refused (422).
5. Ask the Match a question. If Gemini is unreachable, the answer still comes from the scorecard.
6. Log in as the admin account and bowl a few extra balls from `/admin`.
7. Press "Get wicket alerts" and wait for a wicket (needs HTTPS; on iPhone, add the site to the home screen first).
8. Load the match page, switch off the network and reload: the last scorecard still shows.
9. On `/companion`, press Speak and ask a question (Chrome or Edge).
10. Watch the page for 2 minutes: the ball number must rise at least every 3 seconds with no gaps after a refresh.

## Common failures
| Symptom | Likely cause |
|---|---|
| Browser console shows a CORS error | `ALLOWED_ORIGINS` does not exactly match the frontend URL |
| Backend exits at start | `JWT_SECRET` shorter than 32 bytes, or database not ready yet; check logs |
| Live updates never connect | `VITE_API_BASE_URL` missing, so the socket points at the frontend host |
| No admin account | `ADMIN_EMAIL` or `ADMIN_PASSWORD` was not set before the first start |
