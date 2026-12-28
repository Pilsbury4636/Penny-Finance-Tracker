import { type SubmitEvent, useState } from 'react'
import { deleteAccount, renameAccount, updateBalance, type Account } from '../api/accounts'
import { Field } from '../Field'
import { useSubmit } from '../useSubmit'

type EditAccountFormProps = {
  account: Account
  /** Called after saving, deleting or cancelling. The list reloads each time, in case only the name was saved. */
  onClose: () => void
}

export function EditAccountForm({ account, onClose }: EditAccountFormProps) {
  const oldBalance = account.currentBalance.toFixed(2)
  const [name, setName] = useState(account.name)
  const [balance, setBalance] = useState(oldBalance)
  const { error, fieldErrors, sending, submit } = useSubmit()

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    submit(async () => {
      if (name !== account.name) await renameAccount(account.id, name)
      // Left alone, the balance is not sent, so it can't undo a transaction added in another tab.
      if (balance !== oldBalance) await updateBalance(account.id, balance)
      onClose()
    })
  }

  function handleDelete() {
    if (!window.confirm(`Delete "${account.name}"? This can't be undone.`)) return
    submit(async () => {
      await deleteAccount(account.id)
      onClose()
    })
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
