import { useEffect, useState } from 'react'
import { getSpending, type CategorySpending } from '../api/transactions'
import { formatMoney, formatPercent } from '../format'

type SpendingListProps = {
  month: string
}

/** The spending of one month: the total, then a bar for each category. */
export function SpendingList({ month }: SpendingListProps) {
  const [spending, setSpending] = useState<CategorySpending[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    getSpending(month).then(setSpending).catch((problem) => setError(problem.message))
  }, [month])

  if (error) return <p className="error" role="alert">{error}</p>
  if (spending === null) return <p className="hint">Loading…</p>
  if (spending.length === 0) return <p className="hint">No expenses this month.</p>

  const total = spending.reduce((sum, item) => sum + item.total, 0)
  // The API puts the biggest first. Its bar is full width, and the others are compared to it.
  const biggest = spending[0].total

  return (
    <>
      <p className="hint">Total spent</p>
      <p className="amount spending-total">{formatMoney(total)}</p>
      <ul className="list">
        {spending.map((item) => (
          <li key={item.categoryId} className="spending-row">
            <span className="row-title">{item.categoryName ?? 'No category'}</span>
            <span>
              <span className="amount">{formatMoney(item.total)}</span>{' '}
              <span className="hint">{formatPercent(item.total / total)}</span>
            </span>
            <div className="bar" style={{ width: `${(item.total / biggest) * 100}%` }} />
          </li>
        ))}
      </ul>
    </>
  )
}
