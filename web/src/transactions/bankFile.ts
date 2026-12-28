import type { Transaction } from '../api/transactions.ts'

/** Which column holds what, counted from 0. */
export type Columns = {
  date: number
  description: number
  /** Money out as well as in, or only money out when moneyIn is set. */
  amount: number
  /** Some banks have a column of their own for money in. */
  moneyIn: number | null
}

export type BankFile = {
  names: string[]
  rows: string[][]
  columns: Columns
}

/** One transaction in the file. The amount is below zero for money out. */
export type BankRow = {
  date: string
  description: string
  amount: number
}

/** Splits CSV text into rows of cells. A cell in quotes can hold commas, line breaks and doubled quotes. */
export function parseCsv(text: string): string[][] {
  const rows: string[][] = []
  let row: string[] = []
  let cell = ''
  let quoted = false

  for (let i = 0; i < text.length; i++) {
    const letter = text[i]
    if (quoted) {
      if (letter !== '"') cell += letter
      else if (text[i + 1] === '"') { cell += '"'; i++ }
      else quoted = false
    } else if (letter === '"') {
      quoted = true
    } else if (letter === ',') {
      row.push(cell)
      cell = ''
    } else if (letter === '\n') {
      rows.push([...row, cell])
      row = []
      cell = ''
    } else if (letter !== '\r') {
      cell += letter
    }
  }
  rows.push([...row, cell])
  return rows.map((cells) => cells.map((value) => value.trim())).filter((cells) => cells.some((value) => value !== ''))
}

/** "12/26/2026" or "2026-12-26" becomes "2026-12-26". Null if it isn't a date that exists. */
function readDate(text: string, dayFirst: boolean): string | null {
  const [, isoYear, isoMonth, isoDay] = /^(\d{4})-(\d{1,2})-(\d{1,2})(?:[T ].*)?$/.exec(text) ?? []
  const [, first, second, year] = /^(\d{1,2})[/.-](\d{1,2})[/.-](\d{4}|\d{2})(?: .*)?$/.exec(text) ?? []
  if (!isoYear && !first) return null

  const parts = isoYear
    ? [isoYear, isoMonth, isoDay]
    : [year.length === 2 ? `20${year}` : year, ...(dayFirst ? [second, first] : [first, second])]
  const date = parts.map((part) => part.padStart(2, '0')).join('-')
  const parsed = new Date(date)
  // Some browsers turn February 30 into March 2.
  return !Number.isNaN(parsed.getTime()) && parsed.toISOString().startsWith(date) ? date : null
}

const isDate = (text: string) => readDate(text, false) !== null || readDate(text, true) !== null

/** "-1,234.50", "$12" or "(12.00)" as a number. Null for anything else, such as "12,50", rather than a guess. */
function readAmount(text: string): number | null {
  const plain = text.replace(/[$\s]/g, '')
  const [, open, sign, digits, close] = /^(\()?([+-])?(\d{1,12}(?:\.\d{1,2})?|\d{1,3}(?:,\d{3}){1,3}(?:\.\d{1,2})?|\.\d{1,2})(\))?$/.exec(plain) ?? []
  if (!digits || Boolean(open) !== Boolean(close)) return null
  const amount = Number(digits.replaceAll(',', ''))
  return open || sign === '-' ? -amount : amount
}

/** Finds the transactions in the file, and guesses which column is which. Null if there are none. */
export function openBankFile(text: string): BankFile | null {
  const table = parseCsv(text.replace(/^\uFEFF/, ''))
  // Some banks put a summary first, and some leave out the names of the columns.
  const start = table.findIndex((cells) => cells.some(isDate) && cells.some((cell) => readAmount(cell) !== null))
  if (start === -1) return null

  const rows = table.slice(start)
  const first = rows[0]
  const names = first.map((_, i) => table[start - 1]?.[i] || `Column ${i + 1}`)
  const named = (...patterns: RegExp[]) =>
    patterns.map((pattern) => names.findIndex((name) => pattern.test(name))).find((i) => i !== -1)

  const date = first.findIndex(isDate)
  const moneyOut = named(/debit|withdraw|money out|paid out/i)
  const moneyIn = named(/credit|deposit|money in|paid in/i)
  const separate = named(/amount/i) === undefined && moneyOut !== undefined && moneyIn !== undefined
  const amount = separate
    ? moneyOut
    : named(/amount/i) ?? first.findIndex((cell, i) => i !== date && readAmount(cell) !== null)
  const longest = first.reduce((best, cell, i) => (i !== date && cell.length > first[best].length ? i : best), date === 0 ? first.length - 1 : 0)
  const description = named(/desc/i, /payee|merchant/i, /name/i, /memo|detail/i) ?? longest

  return { names, rows, columns: { date, description, amount, moneyIn: separate ? moneyIn : null } }
}

/** Reads the transactions. Rows without a usable date or amount, and pending ones, are only counted. */
export function readRows(rows: string[][], columns: Columns, flip: boolean): { read: BankRow[]; leftOut: number } {
  // 26/12/2026 can only be day first. If no row settles it, the month is first, as in the US.
  const dayFirst = rows.some((cells) => Number(/^(\d{1,2})[/.-]/.exec(cells[columns.date] ?? '')?.[1]) > 12)

  const read = rows.flatMap((cells) => {
    const date = readDate(cells[columns.date] ?? '', dayFirst)
    let amount = readAmount(cells[columns.amount] ?? '')
    if (columns.moneyIn !== null) {
      const moneyIn = readAmount(cells[columns.moneyIn] ?? '')
      amount = moneyIn ? Math.abs(moneyIn) : amount && -Math.abs(amount)
    } else if (flip && amount) {
      amount = -amount
    }
    // A pending payment can still change its date and amount, and would then be added twice.
    if (!date || !amount || cells.some((cell) => /^pending$/i.test(cell))) return []
    return [{ date, amount, description: (cells[columns.description] ?? '').replace(/\s+/g, ' ').slice(0, 255) }]
  })
  return { read, leftOut: rows.length - read.length }
}

/** A transfer can reach the other bank a few days later. */
export const TRANSFER_DAYS = 3

/** Moves a date like "2026-12-26" forward, or back with a minus number. */
export function addDays(date: string, count: number): string {
  const moved = new Date(date)
  moved.setUTCDate(moved.getUTCDate() + count)
  return moved.toISOString().slice(0, 10)
}

/**
 * Says for each row whether the account already has it: the same day and amount, or a transfer of that amount
 * a few days off. Each saved transaction counts for one row, so buying the same coffee twice still gives two.
 */
export function findDuplicates(rows: BankRow[], saved: Transaction[], accountId: number): boolean[] {
  const left = saved.map((transaction) => ({
    ...transaction,
    signed: transaction.type === 'INCOME' || transaction.toAccountId === accountId ? transaction.amount : -transaction.amount,
  }))
  function take(row: BankRow, days: number): boolean {
    const match = left.findIndex(({ signed, type, date }) => signed === row.amount && (days === 0
      ? date === row.date
      : type === 'TRANSFER' && date >= addDays(row.date, -days) && date <= addDays(row.date, days)))
    if (match !== -1) left.splice(match, 1)
    return match !== -1
  }
  // Exact days first, so a near one can't take their match.
  const exact = rows.map((row) => take(row, 0))
  return rows.map((row, i) => exact[i] || take(row, TRANSFER_DAYS))
}
