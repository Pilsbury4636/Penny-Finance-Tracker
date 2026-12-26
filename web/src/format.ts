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
