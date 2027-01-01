# Code Battle Arena

A real-time, head-to-head Java coding challenge. Create a room, invite a rival with a six-character code, solve the same problem, and race to pass every test case.

## Stack

- **Frontend:** React, Vite, Monaco Editor, STOMP over WebSocket
- **Backend:** Java 21, Spring Boot, Spring WebSocket, Spring Data JPA
- **Database:** MySQL
- **Code execution:** Docker-isolated Java runner

## Run locally

### Requirements

- Java 21+
- Node.js 20.19+ or 22.12+
- MySQL
- Docker available to the backend process

Create a MySQL database named `code_battle`. Configure these backend environment variables:

| Variable | Purpose |
| --- | --- |
| `DATABASE_URL` | JDBC URL (defaults to local `code_battle`) |
| `DB_USERNAME` | Database username (defaults to `root`) |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | Long, random signing secret |
| `FRONTEND_ORIGINS` | Comma-separated allowed browser origins |

### Start the backend

From the `backend` directory:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

The API listens on port 8080. The code runner requires Docker and pulls the configured Java runtime image when needed.

### Start the frontend

From the `frontend` directory:

```bash
npm install
npm run dev
```

Open the Vite URL shown in the terminal (normally `http://localhost:5173`).

## Deployment

The frontend and backend can run on separate hosts. Set `VITE_API_URL` in the frontend build environment to the backend's public HTTPS origin, without a trailing slash:

```text
VITE_API_URL=https://your-backend.example.com
```

Set `FRONTEND_ORIGINS` on the backend to the exact deployed frontend origin, including `https://` and excluding a trailing slash. The frontend automatically uses secure WebSockets (`wss://`) when served over HTTPS.

The backend also needs a reachable MySQL database, `DATABASE_URL`, `DB_USERNAME`, `DB_PASSWORD`, and a strong `JWT_SECRET`. Docker must be available to the backend host for code execution; a host that does not permit Docker cannot run submissions with the current runner.

## 1v1 match flow

1. A host creates a room and receives a private seat token.
2. A second player joins with the room code and receives a different seat token.
3. The server starts the match after a short countdown.
4. Submissions are judged against the room's assigned problem.
5. The first valid all-tests-passed submission wins. If the server-side timer expires first, the result is recorded as a draw.
6. Room updates and rival progress are broadcast over WebSocket.

Seat tokens are returned only in the direct create/join HTTP response; they are not included in the public room payload or WebSocket broadcasts.

## Current operational limitation

Active rooms and seat tokens are stored in process memory. A backend restart clears active rooms and their matches. Match history is stored in MySQL. Multi-instance room coordination and durable active-match recovery require shared room storage and are not claimed by this implementation.
