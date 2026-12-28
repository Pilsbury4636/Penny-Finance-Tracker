import { useState } from 'react'
import type { Account } from '../api/accounts'
import { accountTypeNames, formatMoney } from '../format'
import { Link } from '../Link'
import { EditAccountForm } from './EditAccountForm'

type AccountRowProps = {
  account: Account
  onChanged: () => void
}

/** One line in the list. It turns into a form while it is being edited. */
export function AccountRow({ account, onChanged }: AccountRowProps) {
  // 'closed' means the form was just closed: the focus then goes back to the button that opened it.
  const [form, setForm] = useState<'untouched' | 'open' | 'closed'>('untouched')

  function handleClose() {
    setForm('closed')
    onChanged()
  }

  if (form === 'open') {
    return (
      <li className="row-form">
        <EditAccountForm account={account} onClose={handleClose} />
      </li>
    )
  }

  return (
    <li className="row">
      <span className="swatch" data-type={account.type} />
      <div>
        <Link to={`/accounts/${account.id}`} className="row-title">{account.name}</Link>
        <p className="hint">{accountTypeNames[account.type]}</p>
      </div>
      <div className="row-end">
        <p className="amount">{formatMoney(account.currentBalance)}</p>
        <div className="row-actions">
          <button
            type="button"
            className="link"
            aria-label={`Edit ${account.name}`}
            autoFocus={form === 'closed'}
            onClick={() => setForm('open')}
          >
            Edit
          </button>
        </div>
      </div>
    </li>
  )
}
