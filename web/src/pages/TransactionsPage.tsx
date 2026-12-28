import { useEffect, useState } from 'react'
import { AddPanel } from '../AddPanel'
import { getAccount, type Account } from '../api/accounts'
import { listCategories, type Category } from '../api/categories'
import { listTransactions, type TransactionPage } from '../api/transactions'
import { formatDay, formatMoney } from '../format'
import { Link } from '../Link'
import { PageHeading } from '../PageHeading'
import { TransactionForm } from '../transactions/TransactionForm'
import { TransactionRow } from '../transactions/TransactionRow'

type TransactionsPageProps = {
  accountId: number
}

export function TransactionsPage({ accountId }: TransactionsPageProps) {
  const [result, setResult] = useState<TransactionPage | null>(null)
  const [account, setAccount] = useState<Account | null>(null)
  const [categories, setCategories] = useState<Category[]>([])
  const [error, setError] = useState<string | null>(null)
  // Adding 1 makes the effect below run again, which reloads everything on the page.
  const [reloads, setReloads] = useState(0)

  useEffect(() => {
    listTransactions(accountId).then(setResult).catch((problem) => setError(problem.message))
    
    getAccount(accountId).then(setAccount)
    .catch((problem) => setError(problem.message))

    listCategories().then(setCategories).catch((problem) => setError(problem.message))
  }, [accountId, reloads])

  function handleChanged() {
    setError(null)
    setReloads((count) => count + 1)
  }

  if (account === null) {
    return (
      <main className="content">
        <Link to="/accounts">Back to accounts</Link>
        {error ? <p className="error" role="alert">{error}</p> : <p className="hint">Loading…</p>}
      </main>
    )
  }

  // The API sends the latest first, so the days are in that order too.
  const days = [...new Set(result?.content.map((transaction) => transaction.date))]

  return (
    <main>
      <header className="strap" data-type={account.type}>
        <Link to="/accounts">Back to accounts</Link>
        <PageHeading title={account.name} />
        <p className="headline">{formatMoney(account.currentBalance)}</p>
      </header>
      <div className="content columns">
        <AddPanel label="Add transaction">
          {(close) => (
            <TransactionForm
              accountId={accountId}
              categories={categories}
              onSaved={() => { close(); handleChanged() }}
              onCancel={close}
            />
          )}
        </AddPanel>
        <div>
          {error ? (
            <p className="error" role="alert">{error}</p>
          ) : result === null ? (
            <p className="hint">Loading…</p>
          ) : result.content.length === 0 ? (
            <p className="hint">No transactions yet. Add your first one, such as today's lunch.</p>
          ) : (
            <>
              {days.map((day) => (
                <section key={day}>
                  <h2 className="day">{formatDay(day)}</h2>
                  <ul className="list">
                    {result.content.filter((transaction) => transaction.date === day).map((transaction) => (
                      <TransactionRow
                        key={transaction.id}
                        transaction={transaction}
                        categories={categories}
                        onChanged={handleChanged}
                      />
                    ))}
                  </ul>
                </section>
              ))}
              {result.page.totalElements > result.content.length && (
                <p className="hint list-note">
                  Showing the latest {result.content.length} of {result.page.totalElements}
                </p>
              )}
            </>
          )}
        </div>
      </div>
    </main>
  )
}
