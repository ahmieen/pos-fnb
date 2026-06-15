/**
 * Money helpers (CLAUDE.md §4 — money is sacred).
 *
 * All monetary amounts in the client are integer **minor units (cents)**.
 * Never use floating-point arithmetic for money. Format only at render time.
 * The server is always the authority on final totals; client math is a preview.
 */
export type Cents = number

/** Format an integer-cents amount as a localized currency string. */
export function formatCents(amount: Cents, currency = 'MYR', locale = 'en-MY'): string {
  return new Intl.NumberFormat(locale, { style: 'currency', currency }).format(amount / 100)
}

/** Sum any number of integer-cents amounts. Returns 0 for no arguments. */
export function addCents(...amounts: Cents[]): Cents {
  return amounts.reduce((sum, amount) => sum + amount, 0)
}

/** Multiply an integer-cents unit price by a (whole) quantity, kept integral. */
export function multiplyCents(amount: Cents, quantity: number): Cents {
  return Math.round(amount * quantity)
}
