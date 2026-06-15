import { Link, Outlet, useNavigate } from 'react-router-dom'
import { ConnectionStatus } from '../components/ConnectionStatus'
import { useAuthStore } from '../store/authStore'

/** Application shell: header with brand, navigation, connection status, and routed content. */
export function RootLayout() {
  const user = useAuthStore((state) => state.user)
  const logout = useAuthStore((state) => state.logout)
  const navigate = useNavigate()

  function onLogout() {
    logout()
    navigate('/', { replace: true })
  }

  return (
    <div className="app-shell">
      <header className="app-shell__header">
        <Link to="/" className="app-shell__brand">
          Smart F&amp;B POS
        </Link>
        <nav className="app-shell__nav">
          <Link to="/">Home</Link>
          <Link to="/menu">Menu</Link>
          <Link to="/checkout">Checkout</Link>
        </nav>
        <span className="app-shell__session">
          <ConnectionStatus />
          {user ? (
            <>
              <span className="app-shell__user">
                {user.username} ({user.role})
              </span>
              <button type="button" onClick={onLogout}>
                Logout
              </button>
            </>
          ) : (
            <Link to="/login">Login</Link>
          )}
        </span>
      </header>
      <main className="app-shell__main">
        <Outlet />
      </main>
    </div>
  )
}
