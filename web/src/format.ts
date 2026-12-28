import type { AccountType } from './api/accounts.ts'

// To let users pick a currency later, start with these two.
const currency = 'USD'
export const currencySymbol = '$'

const money = new Intl.NumberFormat(undefined, {
  style: 'currency',
  currency,
  currencyDisplay: 'narrowSymbol',
  // Up to 4, so an older amount saved with more decimals is shown as it is, not rounded.
  maximumFractionDigits: 4,
  // Never "-$0.00", which adding up amounts could otherwise give.
  signDisplay: 'negative',
})

/** 1234.5 becomes "$1,234.50". */
export function formatMoney(amount: number): string {
  return money.format(amount)
}

/** Adds up amounts. Rounded, because 0.3 - 0.1 - 0.2 is otherwise a hair below zero. */
export function sumMoney(amounts: number[]): number {
  return Math.round(amounts.reduce((sum, amount) => sum + amount, 0) * 10_000) / 10_000
}

/** True while the text could be an amount with at most 2 decimals. Empty text and a minus sign are fine. */
export function fitsMoney(text: string): boolean {
  return /^-?\d*\.?\d{0,2}$/.test(text)
}

/** What to show on the page for each account type. */
export const accountTypeNames: Record<AccountType, string> = {
  CHECKING: 'Checking',
  SAVINGS: 'Savings',
  CREDIT_CARD: 'Credit card',
  CASH: 'Cash',
  INVESTMENT: 'Investment',
}

const day = new Intl.DateTimeFormat(undefined, { dateStyle: 'full', timeZone: 'UTC' })

/** "2026-12-26" becomes "Saturday, December 26, 2026". UTC on both sides, so the day never shifts. */
export function formatDay(date: string): string {
  return day.format(new Date(date))
}

const monthName = new Intl.DateTimeFormat(undefined, { month: 'long', year: 'numeric', timeZone: 'UTC' })

/** "2026-12" becomes "December 2026". */
export function formatMonth(month: string): string {
  return monthName.format(new Date(month))
}

/** Moves a month like "2026-12" forward, or back with a minus number. */
export function addMonths(month: string, count: number): string {
  const date = new Date(month)
  date.setUTCMonth(date.getUTCMonth() + count)
  return date.toISOString().slice(0, 7)
}

const percent = new Intl.NumberFormat(undefined, { style: 'percent' })

/** 0.256 becomes "26%", and a small part becomes "<1%" instead of "0%". */
export function formatPercent(part: number): string {
  return part < 0.01 ? `<${percent.format(0.01)}` : percent.format(part)
}

/** Today on the user's own calendar, as "2026-12-26". Sweden writes dates that way. */
export function today(): string {
  return new Date().toLocaleDateString('sv-SE')
}
