import { useEffect, useState } from 'react'
import { AccountRow } from '../accounts/AccountRow'
import { AccountSplit } from '../accounts/AccountSplit'
import { AddAccountForm } from '../accounts/AddAccountForm'
import { AddPanel } from '../AddPanel'
import { listAccounts, type Account } from '../api/accounts'
import { PageHeading } from '../PageHeading'

export function AccountsPage() {
  // null means "still loading". An empty list means "loaded, but there are none".
  const [accounts, setAccounts] = useState<Account[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  // Adding 1 makes the effect below run again, which reloads the list.
  const [reloads, setReloads] = useState(0)

  useEffect(() => {
    //Load the accounts the set the accounts
    listAccounts().then(setAccounts).catch((problem) => setError(problem.message))
  }, [reloads])

  function handleChanged() {
    setError(null)
    setReloads((count) => count + 1)
  }

  return (
    <main className="content">
      <PageHeading title="Accounts" unseen />
      {accounts !== null && accounts.length > 0 && <AccountSplit accounts={accounts} />}
      <div className="columns">
        <section>
          {error ? (
            <p className="error" role="alert">{error}</p>
          ) : accounts === null ? (
            <p className="hint">Loading…</p>
          ) : accounts.length === 0 ? (
            <p className="hint">No accounts yet. Add your first one, such as your checking account.</p>
          ) : (
            <ul className="list">
              {accounts.map((account) => (
                <AccountRow key={account.id} account={account} onChanged={handleChanged} />
              ))}
            </ul>
          )}
        </section>
        <AddPanel label="Add account">
          {(close) => <AddAccountForm onAdded={() => { close(); handleChanged() }} onCancel={close} />}
        </AddPanel>
      </div>
    </main>
  )
}
