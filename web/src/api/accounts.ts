import { request } from './client.ts'

/** The same names as the AccountType enum in the Java code. */
export type AccountType = 'CHECKING' | 'SAVINGS' | 'CREDIT_CARD' | 'CASH' | 'INVESTMENT'

/** Matches AccountResponse in the Java code. */
export type Account = {
  id: number
  name: string
  type: AccountType
  openingBalance: number
  currentBalance: number
  createdAt: string
}

/** Returns all of the logged-in users accounts. */
export function listAccounts() : Promise<Account[]> {
  return request<Account[]>('GET', '/accounts')
}

/** Returns one account, with its balance. */
export function getAccount(id: number): Promise<Account> {
  return request<Account>('GET', `/accounts/${id}`)
}

/** Sets what the balance is now. The API moves the opening balance to match. */
export async function updateBalance(accountId: number, currentBalance: string): Promise<void> {
  await request('PUT', `/accounts/${accountId}/balance`, { currentBalance })
}

/** Creates an account */
export function createAccount(name: string, type: AccountType, openingBalance: string) : Promise<Account>{
  return request<Account>('POST', '/accounts', { name, type, openingBalance })
}

/** Renames an account. The API replies with nothing. */
export function renameAccount(id: number, name: string): Promise<void> {
  return request<void>('PATCH', `/accounts/${id}`, { name })
}

/** Deletes an account. The API refuses if it still has transactions. */
export function deleteAccount(id: number): Promise<void> {
  return request<void>('DELETE', `/accounts/${id}`)
}
