import { type SubmitEvent, useState } from 'react'
import { deleteAccount, renameAccount, updateBalance, type Account } from '../api/accounts'
import { ApiError } from '../api/client'
import { Field } from '../Field'

type EditAccountFormProps = {
  account: Account
  /** Called after saving, deleting or cancelling. The list reloads each time, in case only the name was saved. */
  onClose: () => void
}

export function EditAccountForm({ account, onClose }: EditAccountFormProps) {
  const oldBalance = account.currentBalance.toFixed(2)
  const [name, setName] = useState(account.name)
  const [balance, setBalance] = useState(oldBalance)
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [sending, setSending] = useState(false)

  /** Runs the requests, then closes the form. If one fails, the form stays open and says why. */
  async function send(requests: () => Promise<void>) {
    setError(null)
    setFieldErrors({})
    setSending(true)

    try {
      await requests()
      onClose()
    } catch (problem) {
      if (problem instanceof ApiError && Object.keys(problem.fields).length > 0) {
        setFieldErrors(problem.fields)
      } else {
        setError(problem instanceof ApiError ? problem.message : 'Something went wrong. Try again.')
      }
      setSending(false)
    }
  }

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    send(async () => {
      if (name !== account.name) await renameAccount(account.id, name)
      // Left alone, the balance is not sent, so it can't undo a transaction added in another tab.
      if (balance !== oldBalance) await updateBalance(account.id, balance)
    })
  }

  function handleDelete() {
    if (!window.confirm(`Delete "${account.name}"? This can't be undone.`)) return
    send(() => deleteAccount(account.id))
  }

  return (
    <form onSubmit={handleSubmit}>
      <Field label="Name" autoComplete="off" autoFocus value={name} onChange={setName} error={fieldErrors.name} />
      <Field
        label="Current balance"
        money
        autoComplete="off"
        value={balance}
        onChange={setBalance}
        hint="Your transactions stay the same. Use a minus sign for money you owe"
        error={fieldErrors.currentBalance}
      />
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={sending}>{sending ? 'Saving…' : 'Save'}</button>
      <div className="form-actions">
        <button type="button" className="link" disabled={sending} onClick={onClose}>Cancel</button>
        <button type="button" className="link danger" disabled={sending} onClick={handleDelete}>Delete account</button>
      </div>
    </form>
  )
}
