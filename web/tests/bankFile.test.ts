import assert from 'node:assert/strict'
import { test } from 'vitest'
import type { Transaction } from '../src/api/transactions.ts'
import { findDuplicates, openBankFile, parseCsv, readRows } from '../src/transactions/bankFile.ts'

/** Reads a file with the columns Penny guesses. */
function read(text: string, flip = false) {
  const file = openBankFile(text)!
  return readRows(file.rows, file.columns, flip)
}

test('cells in quotes keep their commas, quotes and line breaks', () => {
  assert.deepEqual(parseCsv('a,"b, ""c""\nd",\r\n\r\n"",e'), [['a', 'b, "c"\nd', ''], ['', 'e']])
})

test('reads one amount column, and leaves out pending rows', () => {
  const file = '\uFEFF"DATE","DESCRIPTION","AMOUNT","CHECK #","STATUS"\n'
    + '"12/26/2026","CORNER  SHOP #12","-1,004.04",,"Posted"\n"12/24/2026","THANK YOU","93.00",,"Posted"\n'
    + '"12/24/2026","CAFE","-3.00",,"Pending"\n'
  assert.deepEqual(read(file), {
    read: [
      { date: '2026-12-26', description: 'CORNER SHOP #12', amount: -1004.04 },
      { date: '2026-12-24', description: 'THANK YOU', amount: 93 },
    ],
    leftOut: 1,
  })
})

test('reads separate columns for money out and money in', () => {
  const file = 'Transaction Date,Posted Date,Card No.,Description,Category,Debit,Credit\n'
    + '2026-12-26,2026-12-27,1234,CAFE,Dining,4.50,\n2026-12-25,2026-12-26,1234,REFUND,Shopping,,20.00\n'
  assert.deepEqual(read(file).read, [
    { date: '2026-12-26', description: 'CAFE', amount: -4.5 },
    { date: '2026-12-25', description: 'REFUND', amount: 20 },
  ])
})

test('reads a file with a summary first, and one without column names', () => {
  const summary = 'Description,,Summary Amt.\nBeginning balance as of 12/01/2026,,"1,234.00"\n\n'
    + 'Date,Description,Amount,Running Bal.\n12/01/2026,Beginning balance as of 12/01/2026,,"1,234.00"\n12/02/2026,CAFE,"-4.50","1,229.50"\n'
  assert.deepEqual(read(summary), { read: [{ date: '2026-12-02', description: 'CAFE', amount: -4.5 }], leftOut: 1 })

  assert.deepEqual(read('"12/02/2026","-4.50","*","","CORNER CAFE"\n').read,
    [{ date: '2026-12-02', description: 'CORNER CAFE', amount: -4.5 }])
})

test('spending without a minus sign can be swapped', () => {
  assert.deepEqual(read('Date,Description,Amount\n12/02/2026,CAFE,4.50\n', true).read.map((row) => row.amount), [-4.5])
})

test('one day above 12 shows that the file writes the day first', () => {
  const dates = (text: string) => read(`Date,Description,Amount\n${text}`).read.map((row) => row.date)
  assert.deepEqual(dates('03/12/2026,A,1\n26/12/2026,B,1\n'), ['2026-12-03', '2026-12-26'])
  assert.deepEqual(dates('03/12/26,A,1\n'), ['2026-03-12'])
})

test('never guesses at an amount or date it cannot read', () => {
  const rows = ['12/01/2026,A,"12,50"', '02/30/2026,B,1.00', '12/01/2026,C,0.00', '12/01/2026,D,(12.50)', '12/01/2026,E,$7']
  const { read: found, leftOut } = read(`Date,Description,Amount\n12/01/2026,OK,1\n${rows.join('\n')}\n`)
  assert.deepEqual(found.map((row) => row.amount), [1, -12.5, 7])
  assert.equal(leftOut, 3)
})

test('a file without transactions is refused', () => {
  for (const text of ['', 'hello', 'Date,Amount\n', 'PK\u0003\u0004,1']) assert.equal(openBankFile(text), null, text)
})

test('each saved transaction makes one row a duplicate, and a transfer may be a few days off', () => {
  const saved = (changes: Partial<Transaction>): Transaction => ({
    id: 1, accountId: 1, toAccountId: null, categoryId: null, type: 'EXPENSE', amount: 5,
    date: '2026-12-10', description: null, createdAt: '', ...changes,
  })
  const row = (date: string, amount: number) => ({ date, amount, description: '' })

  assert.deepEqual(findDuplicates([row('2026-12-10', -5), row('2026-12-10', -5)], [saved({})], 1), [true, false])
  assert.deepEqual(findDuplicates([row('2026-12-11', -5), row('2026-12-10', 5)], [saved({})], 1), [false, false])

  const payment = saved({ type: 'TRANSFER', toAccountId: 2 })
  assert.deepEqual(findDuplicates([row('2026-12-13', 5)], [payment], 2), [true])
  assert.deepEqual(findDuplicates([row('2026-12-14', 5)], [payment], 2), [false])
  assert.deepEqual(findDuplicates([row('2026-12-08', -5), row('2026-12-10', -5)], [payment], 1), [false, true])
})
