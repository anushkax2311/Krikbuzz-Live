# 🏏 Krikbuzz Live
### Every Ball Has a Brain.

**Krikbuzz Live** is a real-time cricket match centre designed to make every ball more engaging. It combines live score updates, AI-powered commentary, match predictions, interactive fan chat, and intelligent match insights in one platform.

Built for cricket fans who want more than just a scoreboard.

## 🚀 Tech Stack

| Layer | Technologies |
|---|---|
| Backend | Java, Spring Boot 4 |
| Frontend | React, TypeScript, Vite, Tailwind CSS |
| Database | PostgreSQL |
| Messaging & Rate Limiting | Redis, Redis Pub/Sub |
| Real-time Communication | WebSockets |
| AI Integration | Google Gemini API |
| Build Tools | Maven, npm |
| Deployment | Docker, Docker Compose |

## ✨ Key Features

### 🏏 Real-Time Match Centre
- Live ball-by-ball score updates.
- Sequenced ball events and match replay.
- Live scorecard and innings tracking.
- WebSocket-based real-time updates.
- Automatic reconnection and missed-event recovery.

### 🤖 AI-Powered Cricket Intelligence
- AI commentary rewrites, with template lines when AI is unavailable.
- Ask the Match: answers come from stored match data; AI only helps classify the question.
- AI-generated innings summaries with key highlights.

### 👥 Fan Engagement
- Real-time fan chat.
- Rate limiting and message moderation.
- Fan and admin roles.
- Over-by-over predictions and a live leaderboard.

### 🔔 Smart Notifications
- Wicket push notifications.
- Offline scorecard support through PWA.
- Voice-enabled Ask the Match.

### ⚡ Performance & Reliability
- Redis Pub/Sub and rate limiting.
- WebSocket fan-out architecture.
- Reconnection support.
- Authentication and signup rate limits.
- Responsive UI with loading, error and empty states.

## 🏗️ Architecture

Krikbuzz Live follows a backend-driven architecture with real-time communication between the server and connected clients.

Key architectural components:
- Spring Boot backend for business logic and REST APIs.
- PostgreSQL for persistent application data.
- Redis for rate limiting and cross-instance event distribution.
- WebSockets for real-time score and match updates.
- React frontend for interactive match visualisation.
- Gemini API for AI-powered cricket features.

For more details, see [ARCHITECTURE.md](ARCHITECTURE.md).

## 📊 Feature Implementation Status

| Feature | Implementation Status |
|---|---|
| Authentication, fan/admin roles | Built |
| Login and signup rate limits | Built |
| Sequenced balls, replay and scorecard | Built |
| WebSocket fan-out and reconnect | Built |
| Match predictions and leaderboard | Built |
| Fan chat, rate limiting and moderation | Built |
| AI commentary and Ask the Match | Built |
| Responsive frontend | Built |
| Redis Pub/Sub across instances | Built |
| AI innings summaries | Built |
| Wicket push notifications | Built |
| Offline scorecard (PWA) | Built |
| Voice-enabled Ask | Built |

*Implementation status does not necessarily indicate production verification. Refer to the test log for tested functionality and pending checks.*

## ⚙️ Getting Started

### Prerequisites

- Java 21
- Apache Maven 3.9+
- Node.js 22+
- Docker and Docker Compose
- Google Gemini API key

### 1. Clone the Repository

```bash
git clone https://github.com/anushkax2311/Krikbuzz-Live.git
cd Krikbuzz-Live
```

### 2. Configure Environment Variables

Copy the example environment file:

```bash
cp .env.example .env
```

Configure the required environment variables, including your database, Redis, JWT secret, admin and Gemini API values.

Never commit your actual API keys or secrets.

### 3. Start Infrastructure

From the project root:

```bash
docker compose up -d
```

### 4. Start the Backend

```bash
set -a; source .env; set +a
cd backend
mvn test
mvn spring-boot:run
```

Spring Boot does not read `.env` by itself, hence the first line. On Windows use Git Bash or WSL.

The backend health endpoint:

```text
http://localhost:8080/api/health
```

Tests using Testcontainers require Docker to be running.

### 5. Start the Frontend

Open another terminal:

```bash
cd frontend
npm install
npm run dev
```

The Vite development server proxies `/api` and `/ws` requests to the backend.

## 🧪 Load Testing

The project includes a WebSocket load-testing script.

With the application running:

```bash
node load-test/ws-load.mjs
```

Default test configuration:
- 50 simulated clients.
- 60-second test duration.
- Configurable target using `BASE_URL`.

## 🔐 Test Accounts

| Role | Credentials |
|---|---|
| Fan | Configure after deployment |
| Admin | Configure using `ADMIN_EMAIL` and `ADMIN_PASSWORD` |

Do not publish actual passwords or production credentials in this repository.

## 📁 Project Documentation

- [Architecture](ARCHITECTURE.md)
- [AI Usage Log](docs/AI_USAGE.md)
- [Test Log](docs/TEST_LOG.md)
- [Deployment Guide](docs/DEPLOY.md)

## 🌐 Live Demo

**Live Application:** (https://krikbuzz-xi.vercel.app/)

## 🎯 Project Goal

Krikbuzz Live aims to transform the traditional cricket scoreboard into an intelligent, interactive and real-time match experience.

From every delivery to every prediction, every ball has a story — and every ball has a brain.

---

**Built with ❤️ for cricket fans.**

Krikbuzz Live aims to transform the traditional cricket scoreboard into an intelligent, interactive and real-time match experience.

From every delivery to every prediction, every ball has a story — and every ball has a brain.

---

**Built with ❤️ for cricket fans.**
