import { useHealth } from '../api/health'

/** Live backend-connectivity indicator driven by the real health check. */
export function ConnectionStatus() {
  const { data, isLoading, isError } = useHealth()

  const state = isLoading ? 'checking' : isError ? 'offline' : 'online'
  const label =
    state === 'checking'
      ? 'Checking backend…'
      : state === 'offline'
        ? 'Backend unreachable'
        : `Backend online (${data?.status ?? 'UP'})`

  return (
    <span className={`conn conn--${state}`} role="status" aria-live="polite">
      <span className="conn__dot" aria-hidden="true" />
      {label}
    </span>
  )
}
