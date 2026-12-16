import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The browser only talks to Vite (http://localhost:5173). Vite forwards every /api call to
// Spring Boot, so for the browser the API has the SAME origin as the page:
// cookies (accessToken, XSRF-TOKEN) are sent automatically and no CORS setup is needed.
const API_TARGET = process.env.API_TARGET ?? 'http://localhost:8080';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: { '/api': API_TARGET },
  },
  preview: {
    port: 4173,
    proxy: { '/api': API_TARGET },
  },
});
