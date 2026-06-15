import { create } from 'zustand'
import type { Cents } from '../lib/money'
import { addCents, multiplyCents } from '../lib/money'

export interface CartModifier {
  readonly id: string
  readonly name: string
  readonly priceDeltaCents: Cents
}

export interface CartLine {
  readonly lineId: string
  readonly menuItemId: string
  readonly name: string
  readonly unitPriceCents: Cents
  readonly quantity: number
  readonly modifiers: readonly CartModifier[]
}

interface CartState {
  readonly lines: readonly CartLine[]
  addLine: (line: CartLine) => void
  removeLine: (lineId: string) => void
  setQuantity: (lineId: string, quantity: number) => void
  clear: () => void
}

/** Total for a single cart line: (unit price + modifier deltas) × quantity. */
export function lineTotalCents(line: CartLine): Cents {
  const modifierTotal = addCents(...line.modifiers.map((modifier) => modifier.priceDeltaCents))
  return multiplyCents(addCents(line.unitPriceCents, modifierTotal), line.quantity)
}

/** Cart subtotal in cents (sum of all line totals). Server remains authoritative. */
export function cartSubtotalCents(lines: readonly CartLine[]): Cents {
  return addCents(...lines.map(lineTotalCents))
}

/** Total quantity of items in the cart (sum of line quantities). */
export function cartItemCount(lines: readonly CartLine[]): number {
  return lines.reduce((total, line) => total + line.quantity, 0)
}

export const useCartStore = create<CartState>((set) => ({
  lines: [],
  addLine: (line) => set((state) => ({ lines: [...state.lines, line] })),
  removeLine: (lineId) =>
    set((state) => ({ lines: state.lines.filter((line) => line.lineId !== lineId) })),
  setQuantity: (lineId, quantity) =>
    set((state) => ({
      lines: state.lines.map((line) =>
        line.lineId === lineId ? { ...line, quantity: Math.max(1, Math.trunc(quantity)) } : line,
      ),
    })),
  clear: () => set({ lines: [] }),
}))
