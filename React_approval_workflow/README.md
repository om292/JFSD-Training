# Approval Workflow — React Starter Project

React frontend for the Stage 5 Spring Boot Approval Workflow API in this repository.

## Included pages

- Login with the backend-issued HttpOnly JWT cookie and CSRF token.
- Dashboard and request list.
- Request creation, detail, submit, approve/reject, close, archive, and delete actions supported by the Stage 5 API.
- Admin-only Users page with paginated user listing and activate/deactivate controls.

The Stage 5 request response does not include an `allowedActions` property. The request detail page derives the visible action buttons from the current status and signed-in role; the backend remains authoritative and rejects invalid transitions.

## Setup & Run

1. Install dependencies:
   ```bash
   npm install
   ```

2. Start the development server (proxies `/api` to `http://localhost:8080` by default):
   ```bash
   npm run dev
   ```
   To point to a different backend port:
   ```bash
   API_TARGET=http://localhost:8081 npm run dev
   ```

3. Open http://localhost:5173 in your browser.
