// @vitest-environment jsdom
import { cleanup, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import App from '../src/App'
import type { Transaction } from '../src/api/transactions'
import { addMonths, today } from '../src/format'

type Sent = { method: string; path: string; query: URLSearchParams; body: unknown }
type Reply = { status: number; body?: unknown }

const penny = { id: 1, username: 'penny', email: 'penny@example.com', createdAt: '', demo: false }
const checking = { id: 1, name: 'Checking', type: 'CHECKING', openingBalance: 0, currentBalance: 500, createdAt: '' }
const card = { id: 2, name: 'Card', type: 'CREDIT_CARD', openingBalance: 0, currentBalance: -120.5, createdAt: '' }
const food = { id: 5, name: 'Food', monthlyBudget: null }

/** The replies of a pretend API, such as 'GET /accounts'. A test changes the ones it cares about. */
let api: Record<string, (sent: Sent) => Reply>
let sent: Sent[]

const ok = (body?: unknown) => () => ({ status: body === undefined ? 204 : 200, body })
const refuse = (status: number, detail: string, errors?: Record<string, string>) => () => ({ status, body: { detail, errors } })
const offline = () => { throw new TypeError('Failed to fetch') }

function transaction(changes: Partial<Transaction> = {}): Transaction {
  return {
    id: 10, accountId: 1, toAccountId: null, categoryId: 5, type: 'EXPENSE', amount: 12.4,
    date: '2026-12-26', description: 'Lunch', createdAt: '', ...changes,
  }
}

const list = (content: Transaction[], totalElements = content.length) =>
  ok({ content, page: { size: 100, number: 0, totalElements, totalPages: 1 } })

/** What was sent with this method and path, oldest first. */
const bodies = (key: string) => sent.filter(({ method, path }) => `${method} ${path}` === key).map(({ body }) => body)

function open(path: string) {
  window.history.replaceState(null, '', path)
  render(<App />)
  return userEvent.setup()
}

beforeEach(() => {
  sent = []
  api = {
    'GET /users/me': ok(penny),
    'GET /accounts': ok([card, checking]),
    'GET /accounts/1': ok(checking),
    'GET /accounts/2': ok(card),
    'GET /categories': ok([food]),
    'GET /transactions': list([transaction()]),
  }
  vi.stubGlobal('fetch', async (url: string, init: RequestInit) => {
    const { pathname, searchParams } = new URL(url, 'http://localhost')
    const request = {
      method: init.method!,
      path: pathname.replace('/api', ''),
      query: searchParams,
      body: init.body === undefined ? undefined : JSON.parse(init.body as string),
    }
    sent.push(request)
    const { status, body } = (api[`${request.method} ${request.path}`] ?? refuse(404, 'Not found'))(request)
    return new Response(body === undefined ? null : JSON.stringify(body), { status })
  })
  // The pretend browser doesn't have this one.
  vi.stubGlobal('scrollTo', () => {})
})

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})

test('a wrong password shows why, and the right one opens the accounts', async () => {
  api['GET /users/me'] = refuse(401, 'A valid login token is required')
  api['POST /auth/web-login'] = refuse(401, 'Invalid username or password')
  const user = open('/')

  await user.type(await screen.findByLabelText('Username'), 'penny')
  await user.type(screen.getByLabelText('Password'), 'test-password-123')
  await user.click(screen.getByRole('button', { name: 'Log in' }))
  expect((await screen.findByRole('alert')).textContent).toBe('Invalid username or password')

  api['POST /auth/web-login'] = ok(penny)
  await user.click(screen.getByRole('button', { name: 'Log in' }))
  expect(await screen.findByRole('heading', { name: 'Accounts' })).toBeTruthy()
  expect(bodies('POST /auth/web-login')[1]).toEqual({ username: 'penny', password: 'test-password-123' })
})

test('a sign-up whose login fails says that the account exists', async () => {
  api['GET /users/me'] = refuse(401, 'A valid login token is required')
  api['POST /users'] = ok(penny)
  api['POST /auth/web-login'] = offline
  const user = open('/')

  await user.click(await screen.findByRole('button', { name: 'Create an account' }))
  await user.type(screen.getByLabelText(/^Username/), 'penny')
  await user.type(screen.getByLabelText('Email'), 'penny@example.com')
  await user.type(screen.getByLabelText(/^Password/), 'test-password-123')
  await user.click(screen.getByRole('button', { name: 'Create account' }))

  expect(await screen.findByRole('heading', { name: 'Log in' })).toBeTruthy()
  expect(screen.getByRole('alert').textContent).toMatch(/account was created/)
})

test('the demo opens without signing up, and says so when it is busy', async () => {
  api['GET /users/me'] = refuse(401, 'A valid login token is required')
  api['POST /auth/demo'] = refuse(429, 'Too many sign-up attempts. Try again later.')
  const user = open('/accounts/99')

  await user.click(await screen.findByRole('button', { name: 'Try the demo' }))
  expect((await screen.findByRole('alert')).textContent).toMatch(/Too many/)

  api['POST /auth/demo'] = ok({ ...penny, username: 'demo-1' })
  await user.click(screen.getByRole('button', { name: 'Try the demo' }))
  expect(await screen.findByRole('heading', { name: 'Accounts' })).toBeTruthy()
  expect(screen.getByText('demo-1')).toBeTruthy()
  expect(window.location.pathname).toBe('/')
})

test('a log out that fails says so, and keeps you logged in', async () => {
  const alert = vi.spyOn(window, 'alert').mockImplementation(() => {})
  api['POST /auth/logout'] = offline
  const user = open('/spending')

  await user.click(await screen.findByRole('button', { name: 'Log out' }))
  await waitFor(() => expect(alert).toHaveBeenCalledWith(expect.stringMatching(/still logged in/)))

  api['POST /auth/logout'] = ok()
  await user.click(screen.getByRole('button', { name: 'Log out' }))
  expect(await screen.findByRole('heading', { name: 'Log in' })).toBeTruthy()
  expect(window.location.pathname).toBe('/')
})

test('accounts show the total, what is owed, and each balance', async () => {
  open('/accounts')

  expect(await screen.findByText('$379.50')).toBeTruthy()
  expect(screen.getByText('$120.50 owed')).toBeTruthy()
  expect(screen.getByText('-$120.50')).toBeTruthy()
  expect(screen.getByRole('link', { name: 'Checking' }).getAttribute('href')).toBe('/accounts/1')
})

test('editing an account sends only what changed, and the focus returns to Edit', async () => {
  api['PATCH /accounts/1'] = ok()
  const user = open('/accounts')

  await user.click(await screen.findByRole('button', { name: 'Edit Checking' }))
  await user.clear(screen.getByLabelText('Name'))
  await user.type(screen.getByLabelText('Name'), 'Everyday')
  await user.click(screen.getByRole('button', { name: 'Save' }))

  const edit = await screen.findByRole('button', { name: 'Edit Checking' })
  expect(document.activeElement).toBe(edit)
  expect(bodies('PATCH /accounts/1')).toEqual([{ name: 'Everyday' }])
  expect(bodies('PUT /accounts/1/balance')).toEqual([])
})

test('adding an expense sends the form and reloads the list', async () => {
  api['POST /transactions'] = ok(transaction())
  const user = open('/accounts/1')

  await user.click(await screen.findByRole('button', { name: 'Add transaction' }))
  await user.type(screen.getByLabelText(/^Amount/), '42.505')
  await user.selectOptions(await screen.findByLabelText('Category'), 'Food')
  await user.type(screen.getByLabelText(/^Description/), 'Dinner')
  api['GET /transactions'] = list([transaction({ id: 11, description: 'Dinner', amount: 42.5 }), transaction()])
  await user.click(screen.getByRole('button', { name: 'Add transaction' }))

  expect(await screen.findByText('Dinner')).toBeTruthy()
  expect(screen.getByText('-$42.50')).toBeTruthy()
  // The third decimal could not be typed.
  expect(bodies('POST /transactions')).toEqual([{
    accountId: 1, toAccountId: null, categoryId: 5, type: 'EXPENSE', amount: '42.50',
    date: expect.stringMatching(/^\d{4}-\d{2}-\d{2}$/), description: 'Dinner',
  }])
  expect(screen.queryByLabelText(/^Amount/)).toBeNull()
})

test('a transfer asks for the other account instead of a category', async () => {
  api['POST /transactions'] = ok(transaction())
  const user = open('/accounts/1')

  await user.click(await screen.findByRole('button', { name: 'Add transaction' }))
  await user.selectOptions(await screen.findByLabelText('Category'), 'Food')
  await user.selectOptions(screen.getByLabelText('Type'), 'Transfer')
  expect(screen.queryByLabelText('Category')).toBeNull()
  await user.type(screen.getByLabelText(/^Amount/), '30')
  await user.selectOptions(screen.getByLabelText(/^To account/), 'Card')
  await user.click(screen.getByRole('button', { name: 'Add transaction' }))

  await waitFor(() => expect(bodies('POST /transactions')).toHaveLength(1))
  expect(bodies('POST /transactions')[0]).toMatchObject({ toAccountId: 2, categoryId: null, type: 'TRANSFER' })
})

test('a transfer is money in for the account it goes to', async () => {
  api['GET /transactions'] = list([transaction({ type: 'TRANSFER', toAccountId: 2, categoryId: null, description: null })])
  open('/accounts/2')

  expect(await screen.findByText('Transfer from Checking')).toBeTruthy()
  expect(screen.getByText('+$12.40')).toBeTruthy()
})

test('a mistake the API finds is shown at its own field, and the form stays open', async () => {
  api['PUT /transactions/10'] = refuse(400, 'Invalid request', { amount: 'must be greater than 0' })
  const user = open('/accounts/1')

  await user.click(await screen.findByRole('button', { name: 'Edit Lunch' }))
  await user.clear(screen.getByLabelText(/^Amount/))
  await user.type(screen.getByLabelText(/^Amount/), '0')
  await user.click(screen.getByRole('button', { name: 'Save changes' }))

  const amount = await screen.findByLabelText(/must be greater than 0/)
  expect(amount.getAttribute('aria-invalid')).toBe('true')
})

test('older transactions can be loaded', async () => {
  api['GET /transactions'] = ({ query }) =>
    list([transaction({ id: Number(query.get('page')) + 1, description: `From page ${query.get('page')}` })], 2)()
  const user = open('/accounts/1')

  expect(await screen.findByText(/Showing the latest 1 of 2/)).toBeTruthy()
  await user.click(screen.getByRole('button', { name: 'Show older' }))

  expect(await screen.findByText('From page 1')).toBeTruthy()
  expect(screen.getByText('From page 0')).toBeTruthy()
  expect(screen.queryByRole('button', { name: 'Show older' })).toBeNull()
})

test('transactions stay visible when the categories fail to load', async () => {
  api['GET /categories'] = offline
  open('/accounts/1')

  expect(await screen.findByRole('alert')).toBeTruthy()
  expect(await screen.findByText('Lunch')).toBeTruthy()
})

test('a transaction is only deleted after you confirm', async () => {
  const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
  api['DELETE /transactions/10'] = ok()
  const user = open('/accounts/1')

  await user.click(await screen.findByRole('button', { name: 'Delete Lunch' }))
  expect(bodies('DELETE /transactions/10')).toHaveLength(0)

  confirm.mockReturnValue(true)
  api['GET /transactions'] = list([])
  await user.click(screen.getByRole('button', { name: 'Delete Lunch' }))
  expect(await screen.findByText(/No transactions yet/)).toBeTruthy()
  expect(bodies('DELETE /transactions/10')).toHaveLength(1)
})

test('a category name that is taken keeps the form open with the reason', async () => {
  api['POST /categories'] = refuse(409, 'You already have a category named Food')
  const user = open('/categories')

  await user.click(await screen.findByRole('button', { name: 'Add category' }))
  await user.type(screen.getByLabelText('Name'), 'Food')
  await user.click(screen.getByRole('button', { name: 'Add category' }))

  expect((await screen.findByRole('alert')).textContent).toBe('You already have a category named Food')
  expect(screen.getByLabelText<HTMLInputElement>('Name').value).toBe('Food')
})

test('editing a category sends only the budget that changed, and an empty one takes it away', async () => {
  api['GET /categories'] = ok([{ ...food, monthlyBudget: 300 }])
  api['PUT /categories/5/budget'] = ok()
  const user = open('/categories')

  expect(await screen.findByText('$300.00 a month')).toBeTruthy()
  await user.click(screen.getByRole('button', { name: 'Edit Food' }))
  await user.clear(screen.getByLabelText(/^Monthly budget/))
  await user.click(screen.getByRole('button', { name: 'Save' }))

  await screen.findByRole('button', { name: 'Edit Food' })
  expect(bodies('PUT /categories/5/budget')).toEqual([{ monthlyBudget: null }])
  expect(bodies('PATCH /categories/5')).toEqual([])
})

test('spending says how much of each budget is left, also before anything is spent', async () => {
  api['GET /categories'] = ok([
    { ...food, monthlyBudget: 300 }, { id: 6, name: 'Fun', monthlyBudget: 60 }, { id: 7, name: 'Bus', monthlyBudget: 50 },
  ])
  api['GET /transactions/spending'] = ok([
    { categoryId: 5, categoryName: 'Food', total: 212.1 }, { categoryId: 6, categoryName: 'Fun', total: 66.05 },
  ])
  open('/spending')

  expect(await screen.findByText('$87.90 left of $300.00')).toBeTruthy()
  expect(screen.getByText('$6.05 over your $60.00 budget')).toBeTruthy()
  const bus = within(screen.getByText('Bus').closest('li')!)
  expect(bus.getByText('$50.00 left of $50.00')).toBeTruthy()
  expect(bus.queryByText(/%/)).toBeNull()
})

test('spending shows each part of the total, and can go back a month', async () => {
  api['GET /transactions/spending'] = ok([
    { categoryId: 5, categoryName: 'Food', total: 75 },
    { categoryId: null, categoryName: null, total: 25 },
  ])
  const user = open('/spending')

  expect(await screen.findByText('$100.00')).toBeTruthy()
  expect(within(screen.getByText('Food').closest('li')!).getByText('75%')).toBeTruthy()
  expect(screen.getByText('No category')).toBeTruthy()

  const months = () => sent.filter(({ path }) => path === '/transactions/spending').map(({ query }) => query.get('month')!)
  const thisMonth = months()[0]
  api['GET /transactions/spending'] = ok([])
  await user.click(screen.getByRole('button', { name: 'Previous' }))
  expect(await screen.findByText('No expenses this month.')).toBeTruthy()
  expect(months().at(-1)! < thisMonth).toBe(true)
})

const bankFile = (text: string) => new File([text], 'bank.csv', { type: 'text/csv' })

test('a bank file is checked first, then its new rows are added together', async () => {
  api['GET /transactions/range'] = ok([transaction({ date: '2026-12-26', amount: 4.5 })])
  api['POST /transactions/import'] = ok()
  const user = open('/accounts/1')

  await user.click(await screen.findByRole('link', { name: 'Import from your bank' }))
  await user.upload(await screen.findByLabelText(/^CSV file/), bankFile(
    'Date,Description,Amount\n12/26/2026,CAFE,-4.50\n12/25/2026,CAFE,-6.00\n12/24/2026,CARD PAYMENT,-30.00\n12/23/2026,PAY,100.00\n'))

  expect(await screen.findByText(/^1 already in Penny/)).toBeTruthy()
  expect(screen.getAllByRole<HTMLInputElement>('checkbox', { name: /CAFE/ }).map((box) => box.checked)).toEqual([false, true])
  await user.selectOptions(screen.getAllByLabelText('Category for CAFE')[0], 'Food')
  await user.selectOptions(screen.getByLabelText('Category for CARD PAYMENT'), 'Card')
  expect(screen.getByText('Your balance goes from $500.00 to $564.00.')).toBeTruthy()
  await user.click(screen.getByRole('button', { name: 'Add 3 transactions' }))

  expect(await screen.findByRole('heading', { name: 'Checking' })).toBeTruthy()
  // Oldest first, and the category picked on one row counts for the other with that name.
  expect(bodies('POST /transactions/import')).toEqual([{ transactions: [
    { accountId: 1, toAccountId: null, categoryId: null, type: 'INCOME', amount: '100.00', date: '2026-12-23', description: 'PAY' },
    { accountId: 1, toAccountId: 2, categoryId: null, type: 'TRANSFER', amount: '30.00', date: '2026-12-24', description: 'CARD PAYMENT' },
    { accountId: 1, toAccountId: null, categoryId: 5, type: 'EXPENSE', amount: '6.00', date: '2026-12-25', description: 'CAFE' },
  ] }])
})

test('an import whose reply got lost is not offered a second time', async () => {
  api['GET /transactions/range'] = ok([])
  api['POST /transactions/import'] = () => {
    api['GET /transactions/range'] = ok([transaction({ date: '2026-12-26', amount: 4.5 })])
    return offline()
  }
  const user = open('/accounts/1/import')

  await user.upload(await screen.findByLabelText(/^CSV file/), bankFile('Date,Description,Amount\n12/26/2026,CAFE,-4.50\n'))
  await user.click(await screen.findByRole('button', { name: 'Add 1 transaction' }))

  expect((await screen.findByRole('alert')).textContent).toMatch(/Can't reach the server/)
  expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Add 0 transactions' }).disabled).toBe(true)
})

test('only demo visitors are offered a sample file, which has rows the demo already holds', async () => {
  const month = addMonths(today().slice(0, 7), -1)
  api['GET /transactions/range'] = ok([
    transaction({ accountId: 2, date: `${month}-24`, amount: 71.36 }),
    transaction({ accountId: 1, toAccountId: 2, type: 'TRANSFER', date: `${month}-20`, amount: 320 }),
  ])
  open('/accounts/2/import')
  await screen.findByLabelText(/^CSV file/)
  expect(screen.queryByRole('button', { name: 'Use a sample file' })).toBeNull()
  cleanup()

  api['GET /users/me'] = ok({ ...penny, demo: true })
  const user = open('/accounts/2/import')
  await user.click(await screen.findByRole('button', { name: 'Use a sample file' }))
  expect(await screen.findByRole('button', { name: 'Add 5 transactions' })).toBeTruthy()
  expect(screen.getByText(/^2 already in Penny/)).toBeTruthy()
})

test('a file that is not from a bank is refused', async () => {
  const user = open('/accounts/1/import')
  await user.upload(await screen.findByLabelText(/^CSV file/), bankFile('hello'))
  expect((await screen.findByRole('alert')).textContent).toMatch(/choose CSV/)
})
