import { useEffect, useState } from 'react'
import { listCategories, type Category } from '../api/categories'
import { getSpending, type CategorySpending } from '../api/transactions'
import { formatMoney, formatPercent, sumMoney } from '../format'

type SpendingListProps = {
  month: string
}

type Loaded = { spending: CategorySpending[]; categories: Category[] }

/** The spending of one month: the total, then a bar for each category, with its budget if it has one. */
export function SpendingList({ month }: SpendingListProps) {
  const [loaded, setLoaded] = useState<Loaded | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    Promise.all([getSpending(month), listCategories()])
      .then(([spending, categories]) => setLoaded({ spending, categories }))
      .catch((problem) => setError(problem.message))
  }, [month])

  if (error) return <p className="error" role="alert">{error}</p>
  if (loaded === null) return <p className="hint">Loading…</p>

  const { spending, categories } = loaded
  const budgets = new Map(categories.map(({ id, monthlyBudget }) => [id, monthlyBudget]))
  const spentOn = new Set(spending.map((item) => item.categoryId))
  // A budget nothing was spent from yet still shows what is left.
  const unspent = categories
    .filter(({ id, monthlyBudget }) => monthlyBudget !== null && !spentOn.has(id))
    .map(({ id, name }) => ({ categoryId: id, categoryName: name, total: 0 }))
  const rows = [...spending, ...unspent].map((item) => ({
    ...item,
    budget: item.categoryId === null ? null : budgets.get(item.categoryId) ?? null,
  }))
  if (rows.length === 0) return <p className="hint">No expenses this month.</p>

  const total = sumMoney(spending.map((item) => item.total))
  // The biggest amount or budget is full width, and everything else is on the same scale.
  const biggest = Math.max(...rows.map((row) => Math.max(row.total, row.budget ?? 0)))

  return (
    <>
      <p className="hint">You spent</p>
      <p className="headline">{formatMoney(total)}</p>
      <ul className="list spending">
        {rows.map(({ categoryId, categoryName, total: spent, budget }) => (
          <li key={categoryId} className="spending-row">
            <span className="row-title">{categoryName ?? 'No category'}</span>
            <span>
              <span className="amount">{formatMoney(spent)}</span>{' '}
              {spent > 0 && <span className="hint percent">{formatPercent(spent / total)}</span>}
            </span>
            <div className="bars">
              {budget !== null && <div className="bar budget" style={{ width: `${(budget / biggest) * 100}%` }} />}
              {spent > 0 && <div className="bar" style={{ width: `${(spent / biggest) * 100}%` }} />}
            </div>
            {budget !== null && <BudgetNote spent={spent} budget={budget} />}
          </li>
        ))}
      </ul>
    </>
  )
}

function BudgetNote({ spent, budget }: { spent: number; budget: number }) {
  const left = sumMoney([budget, -spent])
  return (
    <p className={left < 0 ? 'budget-note over' : 'budget-note'}>
      {left < 0
        ? `${formatMoney(-left)} over your ${formatMoney(budget)} budget`
        : `${formatMoney(left)} left of ${formatMoney(budget)}`}
    </p>
  )
}
