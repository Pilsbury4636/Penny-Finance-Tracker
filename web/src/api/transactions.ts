import { request } from './client.ts'

/** The same names as the TransactionType enum in the Java code. */
export type TransactionType = 'INCOME' | 'EXPENSE'

/** Matches TransactionResponse in the Java code. */
export type Transaction = {
  id: number
  accountId: number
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

/** Returns up to 100 of the accounts transactions, latest first */
export function listTransactions(accountId: number) : Promise<TransactionPage> {
  return request<TransactionPage>('GET', `/transactions?accountId=${accountId}&size=100&sort=id,desc`)
}

/**  Creates a new transaction */
  export function createTransaction(transaction: NewTransaction) : Promise<Transaction> {
    return request<Transaction>('POST', '/transactions', transaction )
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
