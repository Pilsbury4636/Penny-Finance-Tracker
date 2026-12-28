import assert from 'node:assert/strict'
import { beforeEach, test } from 'vitest'
import { createAccount, deleteAccount, getAccount, renameAccount, updateBalance } from '../src/api/accounts.ts'
import { createCategory, deleteCategory, listCategories, renameCategory, setBudget } from '../src/api/categories.ts'
import { getMe, login, logout, register } from '../src/api/auth.ts'
import { ApiError } from '../src/api/client.ts'
import { createTransaction, deleteTransaction, getSpending, listTransactions, updateTransaction } from '../src/api/transactions.ts'

type Sent = { url: string; method: string; headers: Record<string, string>; body: unknown }

let sent: Sent[]
let reloads: number

/** Replaces the network: every request gets this reply and is written down in `sent`. */
function replyWith(status: number, body?: unknown) {
  globalThis.fetch = async (url, init) => {
    sent.push({
      url: String(url),
      method: init!.method!,
      headers: init!.headers as Record<string, string>,
      body: init!.body === undefined ? undefined : JSON.parse(init!.body as string),
    })
    return new Response(body === undefined ? null : JSON.stringify(body), { status })
  }
}

beforeEach(() => {
  sent = []
  reloads = 0
  Object.assign(globalThis, { window: { location: { reload: () => reloads++ } } })
})

test('sends the header the login cookie needs, and returns the reply', async () => {
  replyWith(200, { id: 1, username: 'penny' })

  assert.equal((await getMe()).username, 'penny')
  assert.equal(sent[0].url, '/api/users/me')
  assert.ok(sent[0].headers['X-Requested-With'])
})

test('sends each form as the API expects it', async () => {
  replyWith(201, {})
  const transaction = { accountId: 4, toAccountId: null, categoryId: null, type: 'EXPENSE', amount: '42.50', date: '2026-12-26', description: '' } as const

  await register('penny', 'penny@example.com', 'test-password-123')
  await createAccount('Cash', 'CASH', '10.5')
  await createTransaction(transaction)

  assert.deepEqual(sent.map(({ method, url, body }) => ({ method, url, body })), [
    {
      method: 'POST',
      url: '/api/users',
      body: { username: 'penny', email: 'penny@example.com', password: 'test-password-123' },
    },
    { method: 'POST', url: '/api/accounts', body: { name: 'Cash', type: 'CASH', openingBalance: '10.5' } },
    { method: 'POST', url: '/api/transactions', body: transaction },
  ])
})

test('puts the account id and the month in the address', async () => {
  replyWith(200, {})

  await getAccount(4)
  await listTransactions(4, 2)
  await getSpending('2026-12')

  assert.equal(sent[0].url, '/api/accounts/4')
  assert.match(sent[1].url, /^\/api\/transactions\?accountId=4&page=2&/)
  assert.equal(sent[2].url, '/api/transactions/spending?month=2026-12')
})

test('edits and deletes the right transaction', async () => {
  const changes = { toAccountId: null, categoryId: 5, type: 'INCOME', amount: '9.99', date: '2026-12-26', description: 'refund' } as const

  replyWith(200, {})
  await updateTransaction(7, changes)
  replyWith(204)
  await deleteTransaction(7)

  assert.deepEqual(sent.map(({ method, url, body }) => ({ method, url, body })), [
    { method: 'PUT', url: '/api/transactions/7', body: changes },
    { method: 'DELETE', url: '/api/transactions/7', body: undefined },
  ])
})

test('edits, renames and deletes the right account', async () => {
  replyWith(200, {})
  await updateBalance(4, '-12.34')
  replyWith(204)
  await renameAccount(4, 'Everyday')
  await deleteAccount(4)

  assert.deepEqual(sent.map(({ method, url, body }) => ({ method, url, body })), [
    { method: 'PUT', url: '/api/accounts/4/balance', body: { currentBalance: '-12.34' } },
    { method: 'PATCH', url: '/api/accounts/4', body: { name: 'Everyday' } },
    { method: 'DELETE', url: '/api/accounts/4', body: undefined },
  ])
})

test('lists, adds, renames and deletes categories', async () => {
  replyWith(200, [])
  await listCategories()
  await createCategory('Food', null)
  replyWith(204)
  await renameCategory(3, 'Groceries')
  await setBudget(3, '300')
  await deleteCategory(3)

  assert.deepEqual(sent.map(({ method, url, body }) => ({ method, url, body })), [
    { method: 'GET', url: '/api/categories', body: undefined },
    { method: 'POST', url: '/api/categories', body: { name: 'Food', monthlyBudget: null } },
    { method: 'PATCH', url: '/api/categories/3', body: { name: 'Groceries' } },
    { method: 'PUT', url: '/api/categories/3/budget', body: { monthlyBudget: '300' } },
    { method: 'DELETE', url: '/api/categories/3', body: undefined },
  ])
})

test('accepts a reply without a body', async () => {
  replyWith(204)

  assert.equal(await logout(), undefined)
})

test('passes on the message and the field errors', async () => {
  replyWith(400, { detail: 'Invalid request content.', errors: { name: 'must not be blank' } })

  await assert.rejects(createAccount(' ', 'CASH', '0'), (problem: ApiError) => {
    assert.equal(problem.status, 400)
    assert.equal(problem.message, 'Invalid request content.')
    assert.deepEqual(problem.fields, { name: 'must not be blank' })
    return true
  })
})

test('explains errors that are not from our API', async () => {
  globalThis.fetch = async () => new Response('<h1>Bad gateway</h1>', { status: 502 })
  await assert.rejects(getMe(), { status: 502, message: /not responding properly/ })

  globalThis.fetch = async () => {
    throw new TypeError('no connection')
  }
  await assert.rejects(getMe(), { status: 0, message: /Can't reach the server/ })
})

test('reloads the page only when a login has ended', async () => {
  replyWith(401, { detail: 'A valid login token is required' })

  await assert.rejects(getMe(), ApiError)
  await assert.rejects(login('penny', 'wrong'), ApiError)
  assert.equal(reloads, 0)

  await assert.rejects(getAccount(4), ApiError)
  assert.equal(reloads, 1)
})
