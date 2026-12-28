import { useEffect, useState } from 'react'
import { AddPanel } from '../AddPanel'
import { getAccount, listAccounts, type Account } from '../api/accounts'
import { listCategories, type Category } from '../api/categories'
import { listTransactions, type Transaction } from '../api/transactions'
import { formatDay, formatMoney } from '../format'
import { Link } from '../Link'
import { PageHeading } from '../PageHeading'
import { TransactionForm } from '../transactions/TransactionForm'
import { TransactionRow } from '../transactions/TransactionRow'

type TransactionsPageProps = {
  accountId: number
}

export function TransactionsPage({ accountId }: TransactionsPageProps) {
  const [transactions, setTransactions] = useState<Transaction[] | null>(null)
  const [total, setTotal] = useState(0)
  // "Show older" adds 1, which loads another 100.
  const [pages, setPages] = useState(1)
  const [account, setAccount] = useState<Account | null>(null)
  const [accounts, setAccounts] = useState<Account[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [error, setError] = useState<string | null>(null)
  // Adding 1 makes the effect below run again, which reloads everything on the page.
  const [reloads, setReloads] = useState(0)

  useEffect(() => {
    // Set to false when newer requests replace these, so a slow old reply can't undo a newer one.
    let current = true
    Promise.all(Array.from({ length: pages }, (_, page) => listTransactions(accountId, page)))
      .then((replies) => {
        if (!current) return
        setTransactions(replies.flatMap((reply) => reply.content))
        setTotal(replies[0].page.totalElements)
      })
      .catch((problem) => setError(problem.message))

    getAccount(accountId).then(setAccount)
    .catch((problem) => setError(problem.message))

    listAccounts().then(setAccounts).catch((problem) => setError(problem.message))
    listCategories().then(setCategories).catch((problem) => setError(problem.message))

    return () => { current = false }
  }, [accountId, pages, reloads])

  function handleChanged() {
    setError(null)
    setReloads((count) => count + 1)
  }

  function showOlder() {
    setError(null)
    setPages((count) => count + 1)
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
  const days = [...new Set(transactions?.map((transaction) => transaction.date))]

  return (
    <main>
      <header className="strap" data-type={account.type}>
        <Link to="/accounts">Back to accounts</Link>
        <PageHeading title={account.name} />
        <p className="headline">{formatMoney(account.currentBalance)}</p>
      </header>
      <div className="content columns">
        <AddPanel
          label="Add transaction"
          other={<Link to={`/accounts/${accountId}/import`} className="import-link">Import from your bank</Link>}
        >
          {(close) => (
            <TransactionForm
              accountId={accountId}
              accounts={accounts}
              categories={categories}
              onSaved={() => { close(); handleChanged() }}
              onCancel={close}
            />
          )}
        </AddPanel>
        <div>
          {error && <p className="error" role="alert">{error}</p>}
          {transactions === null ? (
            !error && <p className="hint">Loading…</p>
          ) : transactions.length === 0 ? (
            <p className="hint">No transactions yet. Add your first one, such as today's lunch.</p>
          ) : (
            <>
              {days.map((day) => (
                <section key={day}>
                  <h2 className="day">{formatDay(day)}</h2>
                  <ul className="list">
                    {transactions.filter((transaction) => transaction.date === day).map((transaction) => (
                      <TransactionRow
                        key={transaction.id}
                        transaction={transaction}
                        accountId={accountId}
                        accounts={accounts}
                        categories={categories}
                        onChanged={handleChanged}
                      />
                    ))}
                  </ul>
                </section>
              ))}
              {total > transactions.length && (
                <p className="hint list-note">
                  Showing the latest {transactions.length} of {total}{' '}
                  <button type="button" className="link" onClick={showOlder}>Show older</button>
                </p>
              )}
            </>
          )}
        </div>
      </div>
    </main>
  )
}
