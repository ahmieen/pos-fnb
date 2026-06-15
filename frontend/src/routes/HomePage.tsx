import { Link } from 'react-router-dom'
import { useMenu } from '../api/menu'

/** Landing page: hero, live menu stats, and feature highlights. */
export function HomePage() {
  const { data } = useMenu()
  const categories = data ?? []
  const itemCount = categories.reduce((total, category) => total + category.items.length, 0)

  return (
    <section className="home">
      <div className="hero">
        <h1>Smart F&amp;B POS</h1>
        <p className="hero__sub">
          Fast ordering, cash &amp; QR payments, and a kitchen-ready flow — on tablet, desktop, or
          mobile.
        </p>
        <div className="hero__cta">
          <Link className="btn-primary" to="/menu">
            Browse Menu →
          </Link>
          <Link className="btn-ghost" to="/checkout">
            View Cart
          </Link>
        </div>
      </div>

      <div className="stat-cards">
        <div className="stat-card">
          <span className="stat-card__num">{categories.length}</span>
          <span>Categories</span>
        </div>
        <div className="stat-card">
          <span className="stat-card__num">{itemCount}</span>
          <span>Menu items</span>
        </div>
        <div className="stat-card">
          <span className="stat-card__num">MYR</span>
          <span>Currency</span>
        </div>
      </div>

      <div className="feature-grid">
        <div className="feature">
          <h3>🧾 Order taking</h3>
          <p>Browse the menu, add items to the cart, and check out in seconds.</p>
        </div>
        <div className="feature">
          <h3>💵 Payments</h3>
          <p>Cash with automatic change, plus card &amp; QR checkout.</p>
        </div>
        <div className="feature">
          <h3>📱 Any device</h3>
          <p>Responsive layout for 10&quot; tablets, desktop terminals, and phones.</p>
        </div>
        <div className="feature">
          <h3>⚡ Accurate totals</h3>
          <p>Service charge &amp; tax are computed by the server on submit.</p>
        </div>
      </div>
    </section>
  )
}
