import { useEffect, useState } from 'react'
import { AccountRow } from '../accounts/AccountRow'
import { AddAccountForm } from '../accounts/AddAccountForm'
import { listAccounts, type Account } from '../api/accounts'
import { TransactionsPage } from './TransactionsPage'

export function AccountsPage() {
  // null means "still loading". An empty list means "loaded, but there are none".
  const [accounts, setAccounts] = useState<Account[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  // Adding 1 makes the effect below run again, which reloads the list.
  const [reloads, setReloads] = useState(0)
  const [opened, setOpened] = useState<Account | null>(null)

  useEffect(() => {
    //Load the accounts the set the accounts
    listAccounts().then(setAccounts).catch((problem) => setError(problem.message))
  }, [reloads])

  function handleChanged() {
    setError(null)
    setReloads((count) => count + 1)
  }

  if (opened) {
    return <TransactionsPage account={opened} onBack={() => setOpened(null)} />
  }

  return (
    <main className="content">
      <h1>Accounts</h1>
      <div className="columns">
        <section className="card">
          {error ? (
            <p className="error" role="alert">{error}</p>
          ) : accounts === null ? (
            <p className="hint">Loading…</p>
          ) : accounts.length === 0 ? (
            <p className="hint">No accounts yet. Add your first one with the form.</p>
          ) : (
            <ul className="list">
              {accounts.map((account) => (
                <AccountRow
                  key={account.id}
                  account={account}
                  onOpen={() => setOpened(account)}
                  onChanged={handleChanged}
                />
              ))}
            </ul>
          )}
        </section>
        <AddAccountForm onAdded={handleChanged} />
      </div>
    </main>
  )
}
