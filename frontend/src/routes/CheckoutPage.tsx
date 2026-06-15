import { useState } from 'react'
import { Link } from 'react-router-dom'
import {
  useCreateOrder,
  usePay,
  type OrderResponse,
  type PayInput,
  type PaymentMethod,
  type TransactionResponse,
} from '../api/orders'
import { useCartStore, cartSubtotalCents, lineTotalCents } from '../store/cartStore'
import { formatCents } from '../lib/money'

export function CheckoutPage() {
  const lines = useCartStore((state) => state.lines)
  const setQuantity = useCartStore((state) => state.setQuantity)
  const removeLine = useCartStore((state) => state.removeLine)
  const clear = useCartStore((state) => state.clear)

  const createOrder = useCreateOrder()
  const pay = usePay()
  const [order, setOrder] = useState<OrderResponse | null>(null)
  const [receipt, setReceipt] = useState<TransactionResponse | null>(null)

  function placeOrder() {
    createOrder.mutate(
      lines.map((line) => ({ menuItemId: Number(line.menuItemId), quantity: line.quantity })),
      {
        onSuccess: (created) => {
          setOrder(created)
          setReceipt(null)
          clear()
        },
      },
    )
  }

  function payNow(method: PaymentMethod) {
    if (!order) return
    const input: PayInput =
      method === 'CASH'
        ? { orderId: order.id, method, amountTenderedCents: order.grandTotalCents }
        : { orderId: order.id, method }
    pay.mutate(input, { onSuccess: setReceipt })
  }

  function startOver() {
    setOrder(null)
    setReceipt(null)
  }

  // 1) Receipt view
  if (receipt) {
    return (
      <section className="checkout">
        <h1>Payment {receipt.status}</h1>
        <dl className="summary">
          <div>
            <dt>Transaction</dt>
            <dd>{receipt.txnRef}</dd>
          </div>
          <div>
            <dt>Method</dt>
            <dd>{receipt.method}</dd>
          </div>
          <div>
            <dt>Amount due</dt>
            <dd>{formatCents(receipt.amountDueCents)}</dd>
          </div>
          {receipt.amountTenderedCents !== null ? (
            <div>
              <dt>Tendered</dt>
              <dd>{formatCents(receipt.amountTenderedCents)}</dd>
            </div>
          ) : null}
          {receipt.changeReturnedCents !== null ? (
            <div>
              <dt>Change</dt>
              <dd>{formatCents(receipt.changeReturnedCents)}</dd>
            </div>
          ) : null}
          {receipt.gatewayRef ? (
            <div>
              <dt>Gateway ref</dt>
              <dd>{receipt.gatewayRef}</dd>
            </div>
          ) : null}
        </dl>
        <button type="button" onClick={startOver}>
          New order
        </button>
      </section>
    )
  }

  // 2) Order placed — awaiting payment
  if (order) {
    return (
      <section className="checkout">
        <h1>Order #{order.queueNumber}</h1>
        <p className="muted">Status: {order.status}</p>
        <ul className="menu-items">
          {order.items.map((item) => (
            <li key={item.menuItemId} className="menu-item">
              <span className="menu-item__name">
                {item.quantity} × {item.itemName}
              </span>
              <span className="menu-item__price">{formatCents(item.lineTotalCents)}</span>
            </li>
          ))}
        </ul>
        <dl className="summary">
          <div>
            <dt>Subtotal</dt>
            <dd>{formatCents(order.subtotalCents)}</dd>
          </div>
          <div>
            <dt>Service charge</dt>
            <dd>{formatCents(order.serviceChargeCents)}</dd>
          </div>
          <div>
            <dt>Tax</dt>
            <dd>{formatCents(order.taxAmountCents)}</dd>
          </div>
          <div className="summary__total">
            <dt>Total</dt>
            <dd>{formatCents(order.grandTotalCents)}</dd>
          </div>
        </dl>
        <div className="pay-actions">
          <button type="button" onClick={() => payNow('CASH')} disabled={pay.isPending}>
            Pay cash (exact)
          </button>
          <button type="button" onClick={() => payNow('CARD')} disabled={pay.isPending}>
            Pay card (mock)
          </button>
        </div>
        {pay.isError ? (
          <p className="error">
            Payment failed: {pay.error instanceof Error ? pay.error.message : 'unknown error'}
          </p>
        ) : null}
      </section>
    )
  }

  // 3) Cart view
  return (
    <section className="checkout">
      <h1>Cart</h1>
      {lines.length === 0 ? (
        <p className="muted">
          Your cart is empty. <Link to="/menu">Browse the menu</Link> to add items.
        </p>
      ) : (
        <>
          <ul className="menu-items">
            {lines.map((line) => (
              <li key={line.lineId} className="menu-item">
                <span className="menu-item__name">{line.name}</span>
                <span className="menu-item__price">{formatCents(lineTotalCents(line))}</span>
                <span className="qty-controls">
                  <button
                    type="button"
                    aria-label="decrease quantity"
                    onClick={() => setQuantity(line.lineId, line.quantity - 1)}
                  >
                    −
                  </button>
                  <span>{line.quantity}</span>
                  <button
                    type="button"
                    aria-label="increase quantity"
                    onClick={() => setQuantity(line.lineId, line.quantity + 1)}
                  >
                    +
                  </button>
                  <button type="button" onClick={() => removeLine(line.lineId)}>
                    Remove
                  </button>
                </span>
              </li>
            ))}
          </ul>
          <p className="muted">
            Subtotal (preview): {formatCents(cartSubtotalCents(lines))} — the server computes the
            final total, service charge, and tax.
          </p>
          <button type="button" onClick={placeOrder} disabled={createOrder.isPending}>
            {createOrder.isPending ? 'Placing…' : 'Place order'}
          </button>
          {createOrder.isError ? (
            <p className="error">
              Could not place order:{' '}
              {createOrder.error instanceof Error ? createOrder.error.message : 'unknown error'}
            </p>
          ) : null}
        </>
      )}
    </section>
  )
}
