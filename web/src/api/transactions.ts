import { request } from './client.ts'

/** The same names as the TransactionType enum in the Java code. */
export type TransactionType = 'INCOME' | 'EXPENSE' | 'TRANSFER'

/** Matches TransactionResponse in the Java code. */
export type Transaction = {
  id: number
  accountId: number
  /** Where the money of a transfer arrives. Null for income and expenses. */
  toAccountId: number | null
  categoryId: number | null
  type: TransactionType
  amount: number
  date: string
  description: string | null
  createdAt: string
}

/** The list endpoint replies in pages: `content` is the transactions, `page` says how many there are in total. */
export type TransactionPage = {
  content: Transaction[]
  page: { size: number; number: number; totalElements: number; totalPages: number }
}

/** What the form sends. Matches CreateTransactionRequest in the Java code, which allows no category. */
export type NewTransaction = {
  accountId: number
  toAccountId: number | null
  categoryId: number | null
  type: TransactionType
  amount: string
  date: string
  description: string
}

/** What the edit form sends. The account can't change, and leaving out the category would clear it. */
export type TransactionChanges = Omit<NewTransaction, 'accountId'>

/** Matches CategorySpending in the Java code. Id and name are null for expenses without a category. */
export type CategorySpending = {
  categoryId: number | null
  categoryName: string | null
  total: number
}

/** Returns 100 of the account's transactions, latest first. Page 0 is the latest 100, page 1 the 100 before those. */
export function listTransactions(accountId: number, page: number): Promise<TransactionPage> {
  return request<TransactionPage>('GET', `/transactions?accountId=${accountId}&page=${page}&size=100&sort=id,desc`)
}

/**  Creates a new transaction */
  export function createTransaction(transaction: NewTransaction) : Promise<Transaction> {
    return request<Transaction>('POST', '/transactions', transaction )
  }

/** Creates all of these, or none of them if the API refuses one. At most 1000. */
export function importTransactions(transactions: NewTransaction[]): Promise<void> {
  return request<void>('POST', '/transactions/import', { transactions })
}

/** Returns the account's transactions from one day up to and including another. */
export function listTransactionsBetween(accountId: number, from: string, to: string): Promise<Transaction[]> {
  return request<Transaction[]>('GET', `/transactions/range?accountId=${accountId}&from=${from}&to=${to}`)
}

/** Replaces a transaction's details and returns the new version. */
export function updateTransaction(id: number, changes: TransactionChanges): Promise<Transaction> {
  return request<Transaction>('PUT', `/transactions/${id}`, changes)
}

/** Returns what was spent per category in one month, such as "2026-12", biggest first. */
export function getSpending(month: string): Promise<CategorySpending[]> {
  return request<CategorySpending[]>('GET', `/transactions/spending?month=${month}`)
}

/** Deletes a transaction for good. The API replies with nothing. */
export function deleteTransaction(id: number): Promise<void> {
  return request<void>('DELETE', `/transactions/${id}`)
}
