import type { AccountType } from './api/accounts'

const money = new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 4 })

/** 1234.5 becomes "1,234.50". */
export function formatMoney(amount: number): string {
  return money.format(amount)
}

/** What to show on the page for each account type. */
export const accountTypeNames: Record<AccountType, string> = {
  CHECKING: 'Checking',
  SAVINGS: 'Savings',
  CREDIT_CARD: 'Credit card',
  CASH: 'Cash',
  INVESTMENT: 'Investment',
}

const day = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeZone: 'UTC' })

/** "2026-12-26" becomes "Dec 26, 2026". UTC on both sides, so the day never shifts. */
export function formatDate(date: string): string {
  return day.format(new Date(date))
}

/** Today on the user's own calendar, as "2026-12-26". Sweden writes dates that way. */
export function today(): string {
  return new Date().toLocaleDateString('sv-SE')
}
