# Code Battle Arena — Frontend

React and Vite client for the Code Battle Arena platform.

## Development

Install dependencies and start the local development server:

```bash
npm install
npm run dev
```

The Vite development server proxies `/api` and `/ws` to the backend at `http://127.0.0.1:8080`.

## Production build

```bash
npm run lint
npm run build
npm run preview
```

## Backend URL

For a separately hosted backend, define `VITE_API_URL` in the frontend build environment. Use the backend's public origin without a trailing slash:

```text
VITE_API_URL=https://your-backend.example.com
```

The same origin is used for REST requests and the STOMP WebSocket connection. HTTPS deployments automatically use `wss://`.

See the repository root README for the full stack, backend configuration, and deployment requirements.
