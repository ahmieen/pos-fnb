import { useQuery } from '@tanstack/react-query'
import { apiFetch } from '../lib/http'

export interface HealthStatus {
  status: string
}

/**
 * Polls the backend health endpoint (`GET /api/v1/health`). Drives the live
 * connection indicator — a real check, not a hard-coded "online" state.
 */
export function useHealth() {
  return useQuery({
    queryKey: ['health'],
    queryFn: () => apiFetch<HealthStatus>('/health'),
    retry: 0,
    refetchInterval: 15_000,
  })
}
