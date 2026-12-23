# Krikbuzz Live
*Every Ball Has a Brain.* A real-time cricket match centre with AI commentary, predictions and fan chat.

**Status:** Phases 1 to 6 and the first frontend slice written. Cricket rules and delivery logic verified; the Spring application is not yet compiled or tested.

- [Architecture](ARCHITECTURE.md)
- [Roadmap](docs/ROADMAP.md)
- [Requirement checklist](docs/REQUIREMENTS.md)
- [AI usage log](docs/AI_USAGE.md)
- [Test log (what was and was not run)](docs/TEST_LOG.md)
- [Walkthrough notes](docs/WALKTHROUGH.md)
- [Deploy guide](docs/DEPLOY.md)

## Load test
With the app running: `node load-test/ws-load.mjs` (50 clients, 60 s).

## Deploy (Render)
New > Blueprint > this repository (`render.yaml`). Set `ADMIN_EMAIL`, `ADMIN_PASSWORD` and `ALLOWED_ORIGINS`, then ping `/api/health` every 10 minutes with an uptime monitor so the free instance stays awake.

## Prerequisites
Java 21, Maven 3.9+, Node 22+, Docker with Compose, a Gemini API key.

## Setup
`cp .env.example .env` and fill in the values. Then, from the repository root:

```bash
docker compose up -d
set -a; source .env; set +a
cd backend
mvn test            # needs Docker running (Testcontainers)
mvn spring-boot:run
```

Check it: `curl http://localhost:8080/api/health`

On Windows, run these in Git Bash or WSL.

## Frontend
`cd frontend && npm install && npm run dev` (needs the backend on port 8080; the dev server proxies `/api` and `/ws`).
For production set `VITE_API_BASE_URL` to the backend's address.
