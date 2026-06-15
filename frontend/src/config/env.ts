/**
 * Typed access to runtime configuration sourced from Vite env vars.
 * Centralised so no component reads `import.meta.env` directly.
 */
// Relative by default so it works in dev (via the Vite proxy) and in production
// (frontend served same-origin by the backend). Override with VITE_API_BASE_URL if needed.
const DEFAULT_API_BASE_URL = '/api/v1'

export const env = {
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL ?? DEFAULT_API_BASE_URL,
} as const
