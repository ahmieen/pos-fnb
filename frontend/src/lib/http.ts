import { env } from '../config/env'
import { useAuthStore } from '../store/authStore'

/** RFC 7807 problem detail returned by the backend on errors. */
export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
}

/** Error thrown for non-2xx API responses, carrying the parsed problem detail. */
export class ApiError extends Error {
  readonly status: number
  readonly problem: ProblemDetail | undefined

  constructor(status: number, message: string, problem?: ProblemDetail) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }
}

export interface RequestOptions extends Omit<RequestInit, 'body' | 'headers'> {
  /** Request body; JSON-serialized automatically when present. */
  body?: unknown
  headers?: Record<string, string>
}

/**
 * Typed fetch wrapper for the backend REST API. Attaches the JWT when signed in, throws
 * {@link ApiError} on failure, and clears the session on 401 so the UI can redirect to login.
 */
export async function apiFetch<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { body, headers, ...rest } = options
  const token = useAuthStore.getState().token
  const response = await fetch(`${env.apiBaseUrl}${path}`, {
    ...rest,
    headers: {
      Accept: 'application/json',
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
    body: body !== undefined ? JSON.stringify(body) : null,
  })

  if (!response.ok) {
    if (response.status === 401) {
      useAuthStore.getState().logout()
    }
    const problem = await safeParseProblem(response)
    throw new ApiError(response.status, problem?.title ?? response.statusText, problem)
  }

  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

async function safeParseProblem(response: Response): Promise<ProblemDetail | undefined> {
  try {
    return (await response.json()) as ProblemDetail
  } catch {
    return undefined
  }
}
