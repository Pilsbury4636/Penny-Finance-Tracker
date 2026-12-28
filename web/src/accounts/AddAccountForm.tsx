import { type SubmitEvent, useState } from 'react'
import { createAccount, type AccountType } from '../api/accounts'
import { Field } from '../Field'
import { useSubmit } from '../useSubmit'
import { accountTypeNames } from '../format'

type AddAccountFormProps = {
  onAdded: () => void
  onCancel: () => void
}

export function AddAccountForm({ onAdded, onCancel }: AddAccountFormProps) {
  const [name, setName] = useState('')
  const [type, setType] = useState<AccountType>('CHECKING')
  const [openingBalance, setOpeningBalance] = useState('0')
  const { error, fieldErrors, sending, submit } = useSubmit()

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    submit(async () => {
      await createAccount(name, type, openingBalance)
      onAdded()
    })
  }

  return (
    <form onSubmit={handleSubmit}>
      <Field label="Name" autoComplete="off" autoFocus value={name} onChange={setName} error={fieldErrors.name} />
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
        money
        value={openingBalance}
        onChange={setOpeningBalance}
        hint="Use a minus sign for money you owe"
        error={fieldErrors.openingBalance}
      />
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={sending}>{sending ? 'Adding…' : 'Add account'}</button>
      <button type="button" className="link" onClick={onCancel}>Cancel</button>
    </form>
  )
}
