import { useState } from 'react'
import type { Category } from '../api/categories'
import { ApiError } from '../api/client'
import { deleteTransaction, type Transaction } from '../api/transactions'
import { formatDate, formatMoney } from '../format'
import { TransactionForm } from './TransactionForm'

type TransactionRowProps = {
  transaction: Transaction
  categories: Category[]
  onChanged: () => void
}

/** One line in the list. It turns into a form while it is being edited. */
export function TransactionRow({ transaction, categories, onChanged }: TransactionRowProps) {
  const [editing, setEditing] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const income = transaction.type === 'INCOME'
  const title = transaction.description ?? (income ? 'Income' : 'Expense')
  const category = categories.find((category) => category.id === transaction.categoryId)

  function handleSaved() {
    setEditing(false)
    onChanged()
  }

  async function handleDelete() {
    if (!window.confirm(`Delete "${title}"? This can't be undone.`)) return
    setError(null)
    setDeleting(true)

    try {
      await deleteTransaction(transaction.id)
      onChanged()
    } catch (problem) {
      setError(problem instanceof ApiError ? problem.message : 'Something went wrong. Try again.')
      setDeleting(false)
    }
  }

  if (editing) {
    return (
      <li className="row-form">
        <TransactionForm
          accountId={transaction.accountId}
          categories={categories}
          transaction={transaction}
          onSaved={handleSaved}
          onCancel={() => setEditing(false)}
        />
      </li>
    )
  }

  return (
    <li className="row">
      <div>
        <p className="row-title">{title}</p>
        <p className="hint">{formatDate(transaction.date)}{category && ` · ${category.name}`}</p>
        {error && <p className="error" role="alert">{error}</p>}
      </div>
      <div className="row-end">
        <p className={income ? 'amount income' : 'amount'}>
          {formatMoney(income ? transaction.amount : -transaction.amount)}
        </p>
        <div className="row-actions">
          <button type="button" className="link" aria-label={`Edit ${title}`} onClick={() => setEditing(true)}>
            Edit
          </button>
          <button
            type="button"
            className="link danger"
            aria-label={`Delete ${title}`}
            disabled={deleting}
            onClick={handleDelete}
          >
            {deleting ? 'Deleting…' : 'Delete'}
          </button>
        </div>
      </div>
    </li>
  )
}
