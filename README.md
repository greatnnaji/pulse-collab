# Pulse Collab

[![CI](https://github.com/greatnnaji/pulse-collab/actions/workflows/ci.yml/badge.svg)](https://github.com/greatnnaji/pulse-collab/actions/workflows/ci.yml)

A WhatsApp-style team chat with real-time messaging, built with Angular, Spring Boot, STOMP over WebSockets, and PostgreSQL.

**Live app:** [pulse-collab-five.vercel.app](https://pulse-collab-five.vercel.app/auth/login)

**API docs:** [Swagger UI](https://pulse-collab-dv92.onrender.com/docs) (call `POST /api/auth/demo`, then paste the token into **Authorize**)

Click **Try the demo** to sign in as Bob with no sign-up. To watch real-time sync, open a second, private window, click **Try as Carol**, and send messages back and forth.

## Demo
[Watch the demo](https://www.youtube.com/watch?v=gal_G-5lElU)

## Screenshots
![Group chat](docs/screenshots/pulse-collab-chat.png)

![Dashboard and member list](docs/screenshots/pulse-collab-dashboard.png)

## Architecture
![Architecture diagram](docs/architecture.svg)

### How a message travels
Messages are **sent over REST** and **received over WebSocket**. The POST goes through the same validation, auth and rate limiting as every other request and is saved before anyone sees it; the broadcast only fans it out.

```mermaid
sequenceDiagram
    participant A as Bob (Angular)
    participant API as Spring Boot
    participant DB as PostgreSQL
    participant B as Carol (Angular)

    Note over A,B: On load, both clients open a STOMP connection to /ws with their JWT<br/>and subscribe to /topic/groups/{groupId} (membership checked)
    A->>API: POST /api/groups/{id}/messages (Bearer JWT)
    API->>API: Validate JWT, check membership, rate limit
    API->>DB: INSERT message
    API-->>A: 201 Created (replaces the optimistic bubble)
    API-)B: STOMP MESSAGE on /topic/groups/{id}
    API-)A: same broadcast (deduplicated client-side)
```

## Design decisions
**STOMP instead of a raw WebSocket.** A raw socket is just a pipe: routing, subscriptions and heartbeats would all be hand-rolled. STOMP gives each group a topic (`/topic/groups/{id}`) that Spring's broker routes to, standard frames with 4-second heartbeats, and two interception points (`CONNECT` and `SUBSCRIBE`) where auth plugs in.

**JWT for HTTP and WebSocket.** The API is stateless: a filter validates the `Authorization: Bearer` header on every request. Browsers can't set headers on a WebSocket handshake, so the client passes the token as a query parameter. The server validates it on STOMP `CONNECT` and checks group membership on every `SUBSCRIBE`, so you can't listen to a group you're not in. The trade-off is that the token can show up in proxy access logs, which is acceptable here because tokens expire after 24 hours.

**Schema owned by migrations.** Flyway applies versioned SQL migrations (`V1`–`V7`), and Hibernate runs with `ddl-auto: validate`, so the app refuses to start if the entities and schema drift apart.

**A public demo that can't be trashed.** The one-click demo signs visitors in as plain members, never the group owner, so they can't remove anyone. Login and messaging are rate limited (10/min per IP and 20/min per user). A nightly job resets the demo chat to its seed conversation and deletes groups visitors created.

**Built for free tiers.** The connection pool drains to zero when idle, so the Neon database can scale to zero. The frontend pings `/health` on load and shows a "waking up the server" banner if Render is cold-starting, instead of looking broken.

## Features
- Real-time group messaging over STOMP/WebSocket, with automatic reconnect
- Groups with owner and member roles, invites, and member management
- JWT authentication with BCrypt-hashed passwords
- One-click demo login, plus a guided two-window live-sync test
- Audit log of auth and membership events
- OpenAPI docs with a working "Try it out" flow
- Rate limiting and a nightly demo reset

## Tech Stack
| Layer | Technology |
|-------|-----------|
| Frontend | Angular 18, TypeScript, SCSS, STOMP.js |
| Backend | Spring Boot 3.2, Java 21, Spring Security, Spring WebSocket (STOMP) |
| Database | PostgreSQL (Neon), Flyway migrations, Spring Data JPA |
| API docs | springdoc-openapi, Swagger UI |
| Testing & CI | JUnit 5, Mockito, GitHub Actions |
| Local dev | Docker Compose (Postgres) |

## Testing
55 backend unit tests (JUnit 5 and Mockito) cover auth, the demo login, groups, invites, messages, rate limiting and the demo reset. CI runs them and a production frontend build on every push and pull request.

```bash
mvn test
```

## Deployment
| Part | Hosted on |
|------|-----------|
| Frontend (Angular) | Vercel |
| Backend (Spring Boot) | Render |
| Database (PostgreSQL) | Neon |

## Run Locally
Requires Java 21, Node 20+, and Docker. The backend's default database settings match the Compose file, so no configuration is needed; `.env.example` lists the optional overrides.

```bash
docker compose up -d postgres
```

```bash
mvn spring-boot:run
```

```bash
cd frontend && npm install && npm start
```

Frontend: http://localhost:4200  
Backend: http://localhost:8080 (API docs at http://localhost:8080/docs)

To load demo users and a sample conversation, run `node scripts/seed-demo-data.mjs` while the backend is up.
