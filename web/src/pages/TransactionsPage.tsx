import { useEffect, useState } from 'react'
import { getBalance, type Account } from '../api/accounts'
import { listCategories, type Category } from '../api/categories'
import { listTransactions, type TransactionPage } from '../api/transactions'
import { formatMoney } from '../format'
import { TransactionForm } from '../transactions/TransactionForm'
import { TransactionRow } from '../transactions/TransactionRow'

type TransactionsPageProps = {
  account: Account
  onBack: () => void
}

export function TransactionsPage({ account, onBack }: TransactionsPageProps) {
  const [result, setResult] = useState<TransactionPage | null>(null)
  const [balance, setBalance] = useState<number | null>(null)
  const [categories, setCategories] = useState<Category[]>([])
  const [error, setError] = useState<string | null>(null)
  // Adding 1 makes the effect below run again, which reloads everything on the page.
  const [reloads, setReloads] = useState(0)

  useEffect(() => {
    listTransactions(account.id).then(setResult).catch((problem) => setError(problem.message))
    
    getBalance(account.id).then((result) => setBalance(result.currentBalance))
    .catch((problem) => setError(problem.message))

    listCategories().then(setCategories).catch((problem) => setError(problem.message))
  }, [account.id, reloads])

  function handleChanged() {
    setError(null)
    setReloads((count) => count + 1)
  }

  return (
    <main className="content">
      <button type="button" className="link" onClick={onBack}>Back to accounts</button>
      <div className="page-title">
        <h1>{account.name}</h1>
        <p className="amount">{balance === null ? '…' : formatMoney(balance)}</p>
      </div>
      <div className="columns">
        <section className="card">
          {error ? (
            <p className="error" role="alert">{error}</p>
          ) : result === null ? (
            <p className="hint">Loading…</p>
          ) : result.content.length === 0 ? (
            <p className="hint">No transactions yet. Add your first one with the form.</p>
          ) : (
            <>
              <ul className="list">
                {result.content.map((transaction) => (
                  <TransactionRow
                    key={transaction.id}
                    transaction={transaction}
                    categories={categories}
                    onChanged={handleChanged}
                  />
                ))}
              </ul>
              {result.page.totalElements > result.content.length && (
                <p className="hint list-note">
                  Showing the latest {result.content.length} of {result.page.totalElements}
                </p>
              )}
            </>
          )}
        </section>
        <section className="card">
          <h2>Add a transaction</h2>
          <TransactionForm accountId={account.id} categories={categories} onSaved={handleChanged} />
        </section>
      </div>
    </main>
  )
}
