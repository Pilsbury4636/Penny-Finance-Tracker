import { useEffect, useState } from 'react'
import { AccountRow } from '../accounts/AccountRow'
import { AddAccountForm } from '../accounts/AddAccountForm'
import { listAccounts, type Account } from '../api/accounts'
import { TransactionsPage } from './TransactionsPage'

export function AccountsPage() {
  // null means "still loading". An empty list means "loaded, but there are none".
  const [accounts, setAccounts] = useState<Account[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [opened, setOpened] = useState<Account | null>(null)

  useEffect(() => {
    //Load the accounts the set the accounts
    listAccounts().then(setAccounts).catch((problem) => setError(problem.message))
  }, [])

  function handleAdded(account: Account) {
    // A new list with everything from the old one, plus the new account, sorted by name like the API does.
    setAccounts((current) => [...(current ?? []), account].sort((a, b) => a.name.localeCompare(b.name)))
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
                <AccountRow key={account.id} account={account} onOpen={() => setOpened(account)} />
              ))}
            </ul>
          )}
        </section>
        <AddAccountForm onAdded={handleAdded} />
      </div>
    </main>
  )
}
