import { useEffect, useState } from 'react'
import type { Account } from '../api/accounts'
import type { Category } from '../api/categories'
import { importTransactions, listTransactionsBetween, type NewTransaction, type Transaction } from '../api/transactions'
import { formatDay, formatMoney, sumMoney } from '../format'
import { navigate } from '../route'
import { useSubmit } from '../useSubmit'
import { addDays, findDuplicates, TRANSFER_DAYS, type BankRow } from './bankFile'

type ImportPreviewProps = {
  account: Account
  accounts: Account[]
  categories: Category[]
  rows: BankRow[]
  /** How many rows of the file could not be used. */
  leftOut: number
}

/** The transactions found in a bank file, to check and pick categories for before they are saved together. */
export function ImportPreview({ account, accounts, categories, rows, leftOut }: ImportPreviewProps) {
  // What the account already has in this period. null means "still loading".
  const [saved, setSaved] = useState<Transaction[] | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)
  // Adding 1 makes the effect below run again.
  const [checks, setChecks] = useState(0)
  // Only the rows the user ticked or unticked. The others are ticked unless they are already in Penny.
  const [ticks, setTicks] = useState<Record<number, boolean>>({})
  // For each description: "c5" is category 5 and "a2" is a transfer with account 2. Rows with the same name share it.
  const [choices, setChoices] = useState<Record<string, string>>({})
  const { error, fieldErrors, sending, submit } = useSubmit()

  const dates = rows.map((row) => row.date).sort()
  const from = dates[0]
  const to = dates.at(-1)

  useEffect(() => {
    if (!from || !to) return
    listTransactionsBetween(account.id, addDays(from, -TRANSFER_DAYS), addDays(to, TRANSFER_DAYS))
      .then(setSaved)
      .catch((problem) => setLoadError(problem.message))
  }, [account.id, from, to, checks])

  if (rows.length === 0) return <p className="error" role="alert">No transactions could be read with these columns.</p>
  if (loadError) return <p className="error" role="alert">{loadError}</p>
  if (saved === null) return <p className="hint">Checking what you already have…</p>

  const duplicates = findDuplicates(rows, saved, account.id)
  const chosen = rows.filter((_, i) => ticks[i] ?? !duplicates[i])
  const already = duplicates.filter(Boolean).length
  const newBalance = sumMoney([account.currentBalance, ...chosen.map((row) => row.amount)])
  const others = accounts.filter((other) => other.id !== account.id)

  function toTransaction(row: BankRow): NewTransaction {
    const choice = choices[row.description] ?? ''
    const id = Number(choice.slice(1))
    const details = { amount: Math.abs(row.amount).toFixed(2), date: row.date, description: row.description }
    if (choice.startsWith('a')) {
      const [accountId, toAccountId] = row.amount > 0 ? [id, account.id] : [account.id, id]
      return { ...details, accountId, toAccountId, categoryId: null, type: 'TRANSFER' }
    }
    return {
      ...details, accountId: account.id, toAccountId: null, categoryId: choice ? id : null,
      type: row.amount > 0 ? 'INCOME' : 'EXPENSE',
    }
  }

  function handleImport() {
    submit(async () => {
      // Oldest first, because the account lists the last one saved on a day at the top.
      const oldestFirst = rows[0].date > rows.at(-1)!.date ? chosen.toReversed() : chosen
      try {
        await importTransactions(oldestFirst.map(toTransaction))
      } catch (problem) {
        // They may have been saved even though the reply got lost, so look again before a second try.
        setSaved(null)
        setChecks((count) => count + 1)
        throw problem
      }
      navigate(`/accounts/${account.id}`)
    })
  }

  return (
    <section>
      <h2>{rows.length} transactions found</h2>
      <p className="hint">
        A category you pick is used for every row with the same name.
        {others.length > 0 && ' For money moved between your own accounts, such as a card payment, pick the other account.'}
      </p>
      {already > 0 && <p className="hint">{already} already in Penny, so not ticked.</p>}
      {leftOut > 0 && <p className="hint">{leftOut} left out: still pending, or without a date or amount Penny can read.</p>}
      <ul className="list">
        {rows.map((row, i) => (
          <li key={i} className="row">
            <label className="tick">
              <input
                type="checkbox"
                checked={ticks[i] ?? !duplicates[i]}
                onChange={(event) => setTicks({ ...ticks, [i]: event.target.checked })}
              />
              <span>
                <span className="row-title">{row.description || 'No description'}</span>
                <span className="hint">{formatDay(row.date)}{duplicates[i] && '. Already in Penny'}</span>
              </span>
            </label>
            <div className="row-end">
              <p className="amount">{row.amount > 0 ? `+${formatMoney(row.amount)}` : formatMoney(row.amount)}</p>
              <select
                aria-label={`Category for ${row.description || 'no description'}`}
                value={choices[row.description] ?? ''}
                onChange={(event) => setChoices({ ...choices, [row.description]: event.target.value })}
              >
                <option value="">No category</option>
                {categories.map((category) => (
                  <option key={category.id} value={`c${category.id}`}>{category.name}</option>
                ))}
                {others.length > 0 && (
                  <optgroup label={row.amount > 0 ? 'Transfer from' : 'Transfer to'}>
                    {others.map((other) => <option key={other.id} value={`a${other.id}`}>{other.name}</option>)}
                  </optgroup>
                )}
              </select>
            </div>
          </li>
        ))}
      </ul>
      <div className="import-end">
        <p>Your balance goes from {formatMoney(account.currentBalance)} to {formatMoney(newBalance)}.</p>
        <p className="hint">If that isn't what your bank says, use Edit on the accounts screen afterwards.</p>
        {(error || Object.keys(fieldErrors).length > 0) && (
          <p className="error" role="alert">{error ?? 'Nothing was added, because a row has a value Penny refuses.'}</p>
        )}
        <button type="button" disabled={sending || chosen.length === 0} onClick={handleImport}>
          {sending ? 'Adding…' : `Add ${chosen.length} ${chosen.length === 1 ? 'transaction' : 'transactions'}`}
        </button>
      </div>
    </section>
  )
}
