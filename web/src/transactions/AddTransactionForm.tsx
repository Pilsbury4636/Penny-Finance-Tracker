import { type SubmitEvent, useState } from 'react'
import { ApiError } from '../api/client'
import { createTransaction, type TransactionType } from '../api/transactions'
import { Field } from '../Field'
import { today } from '../format'

type AddTransactionFormProps = {
  accountId: number
  onAdded: () => void
}

export function AddTransactionForm({ accountId, onAdded }: AddTransactionFormProps) {
  const [type, setType] = useState<TransactionType>('EXPENSE')
  const [amount, setAmount] = useState('')
  const [date, setDate] = useState(today())
  const [description, setDescription] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [sending, setSending] = useState(false)

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    // TODO 4: the same shape as AddAccountForm. In the try:
    // wait for createTransaction({ accountId, type, amount, date, description }),
    // then call onAdded() with nothing in it, then empty the amount and description.
    event.preventDefault()
    setError(null)
    setFieldErrors({})
    setSending(true)

    try {
      await createTransaction({ accountId, type, amount, date, description })
      onAdded()
      setAmount('')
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
    <section className="card">
      <h2>Add a transaction</h2>
      <form onSubmit={handleSubmit}>
        <label className="field">
          <span>Type</span>
          <select value={type} onChange={(event) => setType(event.target.value as TransactionType)}>
            <option value="EXPENSE">Expense</option>
            <option value="INCOME">Income</option>
          </select>
          {fieldErrors.type && <small className="error">{fieldErrors.type}</small>}
        </label>
        <Field
          label="Amount"
          type="number"
          step="0.01"
          value={amount}
          onChange={setAmount}
          error={fieldErrors.amount}
        />
        <Field label="Date" type="date" value={date} onChange={setDate} error={fieldErrors.date} />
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
        <button disabled={sending}>{sending ? 'Adding…' : 'Add transaction'}</button>
      </form>
    </section>
  )
}
