import { useMutation } from '@tanstack/react-query'
import { apiFetch } from '../lib/http'

export interface OrderItemResponse {
  menuItemId: number
  itemName: string
  unitPriceCents: number
  quantity: number
  lineTotalCents: number
}

export interface OrderResponse {
  id: number
  queueNumber: number
  status: string
  currency: string
  subtotalCents: number
  serviceChargeCents: number
  taxAmountCents: number
  grandTotalCents: number
  items: OrderItemResponse[]
}

export interface CreateOrderLine {
  menuItemId: number
  quantity: number
}

export interface TransactionResponse {
  txnRef: string
  orderId: number
  status: string
  method: string
  amountDueCents: number
  amountTenderedCents: number | null
  changeReturnedCents: number | null
  gatewayRef: string | null
  offline: boolean
}

export type PaymentMethod = 'CASH' | 'CARD' | 'QR'

export interface PayInput {
  orderId: number
  method: PaymentMethod
  amountTenderedCents?: number
}

/** Creates an order; the server computes authoritative totals + queue number. */
export function useCreateOrder() {
  return useMutation({
    mutationFn: (lines: CreateOrderLine[]) =>
      apiFetch<OrderResponse>('/orders', { method: 'POST', body: { items: lines } }),
  })
}

/** Pays an order (cash settled locally; card/QR via the gateway). */
export function usePay() {
  return useMutation({
    mutationFn: (input: PayInput) =>
      apiFetch<TransactionResponse>('/payments', { method: 'POST', body: input }),
  })
}
