import { type SubmitEvent, useState } from 'react'
import type { Category } from '../api/categories'
import { ApiError } from '../api/client'
import { createTransaction, updateTransaction, type Transaction, type TransactionType } from '../api/transactions'
import { Field } from '../Field'
import { today } from '../format'

type TransactionFormProps = {
  accountId: number
  categories: Category[]
  /** The transaction to edit. Left out when adding a new one. */
  transaction?: Transaction
  onSaved: () => void
  onCancel?: () => void
}

/** Adds a new transaction, or edits the one it is given. */
export function TransactionForm({ accountId, categories, transaction, onSaved, onCancel }: TransactionFormProps) {
  const [type, setType] = useState<TransactionType>(transaction?.type ?? 'EXPENSE')
  const [amount, setAmount] = useState(transaction ? transaction.amount.toFixed(2) : '')
  const [date, setDate] = useState(transaction?.date ?? today())
  const [categoryId, setCategoryId] = useState(transaction?.categoryId ?? null)
  const [description, setDescription] = useState(transaction?.description ?? '')
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [sending, setSending] = useState(false)

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setFieldErrors({})
    setSending(true)

    try {
      if (transaction) {
        await updateTransaction(transaction.id, { categoryId, type, amount, date, description })
      } else {
        await createTransaction({ accountId, categoryId, type, amount, date, description })
      }
      onSaved()
      setAmount('')
      setCategoryId(null)
      setDescription('')
    } catch (problem) {
      if (problem instanceof ApiError && Object.keys(problem.fields).length > 0) {
        setFieldErrors(problem.fields)
      } else {
        setError(problem instanceof ApiError ? problem.message : 'Something went wrong. Try again.')
      }
    } finally {
      setSending(false)
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <label className="field">
        <span>Type</span>
        <select autoFocus={transaction !== undefined} value={type} onChange={(event) => setType(event.target.value as TransactionType)}>
          <option value="EXPENSE">Expense</option>
          <option value="INCOME">Income</option>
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
      {onCancel && <button type="button" className="link" onClick={onCancel}>Cancel</button>}
    </form>
  )
}
