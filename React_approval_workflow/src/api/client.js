import axios from 'axios';

/**
 * One Axios instance for the whole app.
 *  - baseURL '/api'        -> Vite forwards it to Spring Boot (vite.config.js)
 *  - withCredentials       -> the HttpOnly accessToken cookie is sent; JavaScript never reads it
 *  - xsrfCookieName/Header -> Axios copies the XSRF-TOKEN cookie into the X-XSRF-TOKEN header
 *                             on POST / PUT / PATCH / DELETE (Spring Security's CSRF check)
 */
const api = axios.create({
  baseURL: '/api',
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
});

/** Every error from the backend becomes an ApiError with the server's message and field errors. */
export class ApiError extends Error {
  constructor(message, status, errors) {
    super(message);
    this.status = status;           // 400, 401, 403, 404, 409 ... (0 = server not reachable)
    this.errors = errors ?? {};     // { title: "must not be blank" } or { code: "INVALID_TRANSITION" }
  }
}

let onUnauthorized = () => {};
/** AuthContext registers what to do when a call returns 401 (session expired or logged out). */
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler;
}

api.interceptors.response.use(
  // success: return the ApiResponse body { success, message, data, timestamp }
  (response) => response.data,
  (error) => {
    const status = error.response?.status ?? 0;
    const body = error.response?.data;
    const message = body?.message
      ?? (status === 0 ? 'Cannot reach the server. Is the backend running?' : 'Unexpected error');
    if (status === 401 && !error.config?.url?.startsWith('/auth/')) {
      onUnauthorized();
    }
    return Promise.reject(new ApiError(message, status, body?.errors));
  },
);

export default api;
