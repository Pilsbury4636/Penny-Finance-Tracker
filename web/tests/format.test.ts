import assert from 'node:assert/strict'
import { test } from 'vitest'
import { addMonths, fitsMoney, formatDay, formatMoney, formatPercent, sumMoney } from '../src/format.ts'

test('an amount can have at most 2 decimals', () => {
  for (const text of ['', '-', '12', '12.', '.5', '12.34', '-12.34']) assert.equal(fitsMoney(text), true, text)
  for (const text of ['12.345', '-0.001', '1e5', '1e-5']) assert.equal(fitsMoney(text), false, text)
})

test('amounts are shown with a dollar sign', () => {
  assert.match(formatMoney(12.5), /\$/)
  assert.doesNotMatch(formatMoney(0.3 - (0.1 + 0.2)), /-/)
})

test('accounts that cancel out add up to exactly zero', () => {
  assert.ok(sumMoney([-0.1, -0.2, 0.3]) === 0)
  assert.equal(sumMoney([2043.83, -431.2, 0.1, 0.2]), 1612.93)
})

test('months roll over into the next and previous year', () => {
  assert.equal(addMonths('2026-12', 1), '2027-01')
  assert.equal(addMonths('2027-01', -1), '2026-12')
})

test('a small part is not shown as 0%', () => {
  assert.match(formatPercent(0.001), /^<1/)
  assert.match(formatPercent(0.256), /^26/)
})

test('a date stays on its own day', () => {
  assert.match(formatDay('2026-12-26'), /26/)
})
