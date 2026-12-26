import { useEffect, useState } from 'react'
import { getBalance, type Account } from '../api/accounts'
import { accountTypeNames, formatMoney } from '../format'

type AccountRowProps = {
  account: Account
}

/** One line in the list. Each row loads its own balance. */
export function AccountRow({ account }: AccountRowProps) {
  const [balance, setBalance] = useState<number | null>(null)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    /** Gets the account balance the sets it to the current balance */
    getBalance(account.id).then((result) => setBalance(result.currentBalance))
      .catch(() => setFailed(true))

  }, [account.id])

  return (
    <li className="account-row">
      <div>
        <p className="account-name">{account.name}</p>
        <p className="hint">{accountTypeNames[account.type]}</p>
      </div>
      {failed ? (
        <p className="error">Balance unavailable</p>
      ) : (
        <p className="amount">{balance === null ? '…' : formatMoney(balance)}</p>
      )}
    </li>
  )
}
