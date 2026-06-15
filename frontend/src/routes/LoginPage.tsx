import { useState, type FormEvent } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useLogin } from '../api/auth'
import { useAuthStore } from '../store/authStore'

export function LoginPage() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const login = useLogin()
  const setAuth = useAuthStore((state) => state.setAuth)
  const navigate = useNavigate()
  const location = useLocation()
  const from = (location.state as { from?: string } | null)?.from ?? '/'

  function onSubmit(event: FormEvent) {
    event.preventDefault()
    login.mutate(
      { username, password },
      {
        onSuccess: (res) => {
          setAuth(res.token, { username: res.username, role: res.role })
          navigate(from, { replace: true })
        },
      },
    )
  }

  return (
    <section className="login">
      <h1>Sign in</h1>
      <form onSubmit={onSubmit} className="login-form">
        <label>
          Username
          <input
            value={username}
            onChange={(event) => setUsername(event.target.value)}
            autoComplete="username"
            required
          />
        </label>
        <label>
          Password
          <input
            type="password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            autoComplete="current-password"
            required
          />
        </label>
        <button type="submit" disabled={login.isPending}>
          {login.isPending ? 'Signing in…' : 'Sign in'}
        </button>
        {login.isError ? (
          <p className="error">
            {login.error instanceof Error ? login.error.message : 'Login failed'}
          </p>
        ) : null}
      </form>
    </section>
  )
}
