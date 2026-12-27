import { useEffect, useState } from 'react'
import { getBalance, type Account } from '../api/accounts'
import { listTransactions, type TransactionPage } from '../api/transactions'
import { formatDate, formatMoney } from '../format'
import { AddTransactionForm } from '../transactions/AddTransactionForm'

type TransactionsPageProps = {
  account: Account
  onBack: () => void
}

export function TransactionsPage({ account, onBack }: TransactionsPageProps) {
  const [result, setResult] = useState<TransactionPage | null>(null)
  const [balance, setBalance] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  // Adding 1 makes the effect below run again, which reloads the list and the balance.
  const [reloads, setReloads] = useState(0)

  useEffect(() => {
    // TODO 3: two separate requests, each with its own .then and .catch:
    // listTransactions for this account, into setResult
    // getBalance for this account, into setBalance (the same as in AccountRow)
    // If either fails, setError(...) with the message.
    listTransactions(account.id).then(setResult).catch((problem) => setError(problem.message))
    
    getBalance(account.id).then((result) => setBalance(result.currentBalance))
    .catch((problem) => setError(problem.message))

  }, [account.id, reloads])

  function handleAdded() {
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
                  <li key={transaction.id} className="row">
                    <div>
                      <p className="row-title">
                        {transaction.description ?? (transaction.type === 'INCOME' ? 'Income' : 'Expense')}
                      </p>
                      <p className="hint">{formatDate(transaction.date)}</p>
                    </div>
                    <p className={transaction.type === 'INCOME' ? 'amount income' : 'amount'}>
                      {formatMoney(transaction.type === 'INCOME' ? transaction.amount : -transaction.amount)}
                    </p>
                  </li>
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
        <AddTransactionForm accountId={account.id} onAdded={handleAdded} />
      </div>
    </main>
  )
}
