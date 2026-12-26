import { type SubmitEvent, useState } from 'react'
import { createAccount, type Account, type AccountType } from '../api/accounts'
import { ApiError } from '../api/client'
import { Field } from '../Field'
import { accountTypeNames } from '../format'

type AddAccountFormProps = {
  onAdded: (account: Account) => void
}

export function AddAccountForm({ onAdded }: AddAccountFormProps) {
  const [name, setName] = useState('')
  const [type, setType] = useState<AccountType>('CHECKING')
  const [openingBalance, setOpeningBalance] = useState('0')
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [sending, setSending] = useState(false)

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setFieldErrors({})
    setSending(true)

    try {
      onAdded(await createAccount(name, type, openingBalance))
      setName('')
      setOpeningBalance('0')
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
      <h2>Add an account</h2>
      <form onSubmit={handleSubmit}>
        <Field label="Name" autoComplete="off" value={name} onChange={setName} error={fieldErrors.name} />
        <label className="field">
          <span>Type</span>
          <select value={type} onChange={(event) => setType(event.target.value as AccountType)}>
            {Object.entries(accountTypeNames).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          {fieldErrors.type && <small className="error">{fieldErrors.type}</small>}
        </label>
        <Field
          label="Opening balance"
          type="number"
          step="0.01"
          value={openingBalance}
          onChange={setOpeningBalance}
          hint="Use a minus sign for money you owe"
          error={fieldErrors.openingBalance}
        />
        {error && <p className="error" role="alert">{error}</p>}
        <button disabled={sending}>{sending ? 'Adding…' : 'Add account'}</button>
      </form>
    </section>
  )
}
