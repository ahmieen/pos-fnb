import { Link } from 'react-router-dom'
import { useMenu, type MenuItem } from '../api/menu'
import { useCartStore, cartItemCount, cartSubtotalCents } from '../store/cartStore'
import { formatCents } from '../lib/money'

export function MenuPage() {
  const { data, isLoading, isError, error } = useMenu()
  const lines = useCartStore((state) => state.lines)
  const addLine = useCartStore((state) => state.addLine)
  const count = cartItemCount(lines)
  const subtotal = cartSubtotalCents(lines)

  function addToCart(item: MenuItem) {
    addLine({
      lineId: crypto.randomUUID(),
      menuItemId: String(item.id),
      name: item.name,
      unitPriceCents: item.priceCents,
      quantity: 1,
      modifiers: [],
    })
  }

  if (isLoading) {
    return <p>Loading menu…</p>
  }
  if (isError) {
    const message = error instanceof Error ? error.message : 'unknown error'
    return <p className="error">Couldn&rsquo;t load the menu: {message}</p>
  }

  const categories = data ?? []
  if (categories.length === 0) {
    return (
      <section className="menu">
        <h1>Menu</h1>
        <p className="muted">No menu yet.</p>
      </section>
    )
  }

  return (
    <section className="menu">
      <h1>Menu</h1>
      {categories.map((category) => (
        <div key={category.id} className="menu-category">
          <h2>{category.name}</h2>
          {category.items.length === 0 ? (
            <p className="muted">No items in this category.</p>
          ) : (
            <ul className="menu-items">
              {category.items.map((item) => (
                <li key={item.id} className="menu-item">
                  <span className="menu-item__name">{item.name}</span>
                  <span className="menu-item__price">
                    {formatCents(item.priceCents, item.currency)}
                  </span>
                  {item.description ? (
                    <span className="menu-item__desc">{item.description}</span>
                  ) : null}
                  <button
                    type="button"
                    className="menu-item__add"
                    onClick={() => addToCart(item)}
                    disabled={!item.available}
                  >
                    {item.available ? 'Add' : 'Unavailable'}
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      ))}

      {count > 0 ? (
        <div className="cart-bar">
          <span className="cart-bar__count">
            🛒 {count} item{count > 1 ? 's' : ''} · {formatCents(subtotal)}
          </span>
          <Link to="/checkout" className="cart-bar__btn">
            Go to Checkout →
          </Link>
        </div>
      ) : null}
    </section>
  )
}
