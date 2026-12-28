import { type SubmitEvent, useState } from 'react'
import type { Account } from '../api/accounts'
import type { Category } from '../api/categories'
import { createTransaction, updateTransaction, type Transaction, type TransactionType } from '../api/transactions'
import { Field } from '../Field'
import { useSubmit } from '../useSubmit'
import { today } from '../format'

type TransactionFormProps = {
  accountId: number
  /** All of the user's accounts, to pick where a transfer goes. */
  accounts: Account[]
  categories: Category[]
  /** The transaction to edit. Left out when adding a new one. */
  transaction?: Transaction
  onSaved: () => void
  onCancel: () => void
}

/** Adds a new transaction, or edits the one it is given. */
export function TransactionForm({ accountId, accounts, categories, transaction, onSaved, onCancel }: TransactionFormProps) {
  const [type, setType] = useState<TransactionType>(transaction?.type ?? 'EXPENSE')
  const [toAccountId, setToAccountId] = useState(transaction?.toAccountId ?? null)
  const [amount, setAmount] = useState(transaction ? transaction.amount.toFixed(2) : '')
  const [date, setDate] = useState(transaction?.date ?? today())
  const [categoryId, setCategoryId] = useState(transaction?.categoryId ?? null)
  const [description, setDescription] = useState(transaction?.description ?? '')
  const { error, fieldErrors, sending, submit } = useSubmit()

  const transfer = type === 'TRANSFER'
  const from = accounts.find((account) => account.id === accountId)
  const others = accounts.filter((account) => account.id !== accountId)

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    submit(async () => {
      const details = {
        // The API refuses a category on a transfer, and a second account on anything else.
        toAccountId: transfer ? toAccountId : null,
        categoryId: transfer ? null : categoryId,
        type, amount, date, description,
      }
      if (transaction) {
        await updateTransaction(transaction.id, details)
      } else {
        await createTransaction({ accountId, ...details })
      }
      onSaved()
    })
  }

  return (
    <form onSubmit={handleSubmit}>
      <label className="field">
        <span>Type</span>
        <select autoFocus value={type} onChange={(event) => setType(event.target.value as TransactionType)}>
          <option value="EXPENSE">Expense</option>
          <option value="INCOME">Income</option>
          {(transfer || others.length > 0) && <option value="TRANSFER">Transfer</option>}
        </select>
        {fieldErrors.type && <small className="error">{fieldErrors.type}</small>}
      </label>
      <Field
        label="Amount"
        money
        value={amount}
        onChange={setAmount}
        error={fieldErrors.amount}
      />
      <Field label="Date" type="date" value={date} onChange={setDate} error={fieldErrors.date} />
      {transfer ? (
        <label className="field">
          <span>To account</span>
          <select
            required
            value={toAccountId ?? ''}
            onChange={(event) => setToAccountId(event.target.value === '' ? null : Number(event.target.value))}
          >
            <option value="">Choose an account</option>
            {others.map((account) => (
              <option key={account.id} value={account.id}>{account.name}</option>
            ))}
          </select>
          {from && <small className="hint">The money leaves {from.name}</small>}
        </label>
      ) : (
        <label className="field">
          <span>Category</span>
          <select
            value={categoryId ?? ''}
            onChange={(event) => setCategoryId(event.target.value === '' ? null : Number(event.target.value))}
          >
            <option value="">No category</option>
            {categories.map((category) => (
              <option key={category.id} value={category.id}>{category.name}</option>
            ))}
          </select>
        </label>
      )}
      <Field
        label="Description"
        autoComplete="off"
        required={false}
        value={description}
        onChange={setDescription}
        hint="Optional"
        error={fieldErrors.description}
      />
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={sending}>{sending ? 'Saving…' : transaction ? 'Save changes' : 'Add transaction'}</button>
      <button type="button" className="link" onClick={onCancel}>Cancel</button>
    </form>
  )
}
