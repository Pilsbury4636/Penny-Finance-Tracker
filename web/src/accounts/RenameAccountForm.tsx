import { type SubmitEvent, useState } from 'react'
import { renameAccount, type Account } from '../api/accounts'
import { ApiError } from '../api/client'
import { Field } from '../Field'

type RenameAccountFormProps = {
  account: Account
  onSaved: () => void
  onCancel: () => void
}

export function RenameAccountForm({ account, onSaved, onCancel }: RenameAccountFormProps) {
  const [name, setName] = useState(account.name)
  const [error, setError] = useState<string | null>(null)
  const [sending, setSending] = useState(false)

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setSending(true)

    try {
      await renameAccount(account.id, name)
      onSaved()
    } catch (problem) {
      // There is only one field, so every message can go under it.
      setError(problem instanceof ApiError ? (problem.fields.name ?? problem.message) : 'Something went wrong. Try again.')
      setSending(false)
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <Field label="Name" autoComplete="off" autoFocus value={name} onChange={setName} error={error ?? undefined} />
      <button disabled={sending}>{sending ? 'Saving…' : 'Save name'}</button>
      <button type="button" className="link" onClick={onCancel}>Cancel</button>
    </form>
  )
}
