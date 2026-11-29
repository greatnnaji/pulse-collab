# Pulse Collab
A WhatsApp-style team collaboration app with real-time messaging, built with Angular, Spring Boot, WebSockets, and PostgreSQL.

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

## Features
- Real-time messaging via WebSockets
- Channel-based team workspaces
- User authentication and session management
- Persistent message history with PostgreSQL

## Tech Stack
| Layer | Technology |
|-------|-----------|
| Frontend | Angular, TypeScript, SCSS |
| Backend | Spring Boot, Java |
| Database | PostgreSQL (Neon) |
| Real-time | WebSockets |
| DevOps | Docker Compose |

## Deployment
| Part | Hosted on |
|------|-----------|
| Frontend (Angular) | Vercel |
| Backend (Spring Boot) | Render |
| Database (PostgreSQL) | Neon |

## Run Locally
```bash
docker-compose up
```
Frontend: http://localhost:4200  
Backend: http://localhost:8080
