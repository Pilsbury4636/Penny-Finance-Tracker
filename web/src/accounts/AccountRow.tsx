import { useEffect, useState } from 'react'
import { deleteAccount, getBalance, type Account } from '../api/accounts'
import { ApiError } from '../api/client'
import { accountTypeNames, formatMoney } from '../format'
import { RenameAccountForm } from './RenameAccountForm'

type AccountRowProps = {
  account: Account
  onOpen: () => void
  onChanged: () => void
}

/** One line in the list. Each row loads its own balance, and turns into a form while it is being renamed. */
export function AccountRow({ account, onOpen, onChanged }: AccountRowProps) {
  const [balance, setBalance] = useState<number | null>(null)
  const [failed, setFailed] = useState(false)
  const [renaming, setRenaming] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    /** Gets the account balance the sets it to the current balance */
    getBalance(account.id).then((result) => setBalance(result.currentBalance))
      .catch(() => setFailed(true))

  }, [account.id])

  function handleRenamed() {
    setRenaming(false)
    onChanged()
  }

  async function handleDelete() {
    if (!window.confirm(`Delete "${account.name}"? This can't be undone.`)) return
    setError(null)
    setDeleting(true)

    try {
      await deleteAccount(account.id)
      onChanged()
    } catch (problem) {
      setError(problem instanceof ApiError ? problem.message : 'Something went wrong. Try again.')
      setDeleting(false)
    }
  }

  if (renaming) {
    return (
      <li className="row-form">
        <RenameAccountForm account={account} onSaved={handleRenamed} onCancel={() => setRenaming(false)} />
      </li>
    )
  }

  return (
    <li className="row">
      <div>
        <button type="button" className="link row-title" onClick={onOpen}>{account.name}</button>
        <p className="hint">{accountTypeNames[account.type]}</p>
        {error && <p className="error" role="alert">{error}</p>}
      </div>
      <div className="row-end">
        {failed ? (
          <p className="error">Balance unavailable</p>
        ) : (
          <p className="amount">{balance === null ? '…' : formatMoney(balance)}</p>
        )}
        <div className="row-actions">
          <button type="button" className="link" aria-label={`Rename ${account.name}`} onClick={() => setRenaming(true)}>
            Rename
          </button>
          <button
            type="button"
            className="link danger"
            aria-label={`Delete ${account.name}`}
            disabled={deleting}
            onClick={handleDelete}
          >
            {deleting ? 'Deleting…' : 'Delete'}
          </button>
        </div>
      </div>
    </li>
  )
}
