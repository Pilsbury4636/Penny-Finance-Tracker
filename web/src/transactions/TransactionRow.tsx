import { useState } from 'react'
import type { Account } from '../api/accounts'
import type { Category } from '../api/categories'
import { deleteTransaction, type Transaction } from '../api/transactions'
import { formatMoney } from '../format'
import { useSubmit } from '../useSubmit'
import { TransactionForm } from './TransactionForm'

type TransactionRowProps = {
  transaction: Transaction
  /** The account whose list this row is in. A transfer is in two lists. */
  accountId: number
  accounts: Account[]
  categories: Category[]
  onChanged: () => void
}

/** One line in the list. It turns into a form while it is being edited. */
export function TransactionRow({ transaction, accountId, accounts, categories, onChanged }: TransactionRowProps) {
  // 'closed' means the form was just closed: the focus then goes back to the button that opened it.
  const [form, setForm] = useState<'untouched' | 'open' | 'closed'>('untouched')
  const { error, sending: deleting, submit } = useSubmit()

  const transfer = transaction.type === 'TRANSFER'
  const incoming = transaction.type === 'INCOME' || transaction.toAccountId === accountId
  const otherId = incoming ? transaction.accountId : transaction.toAccountId
  const other = accounts.find((account) => account.id === otherId)?.name ?? 'another account'
  const kind = transfer ? `Transfer ${incoming ? 'from' : 'to'} ${other}` : incoming ? 'Income' : 'Expense'
  const title = transaction.description ?? kind
  const category = categories.find((category) => category.id === transaction.categoryId)?.name
  // A transfer without a description already says this in its title.
  const detail = transfer && transaction.description ? kind : category

  function handleSaved() {
    setForm('closed')
    onChanged()
  }

  function handleDelete() {
    if (!window.confirm(`Delete "${title}"? This can't be undone.`)) return
    submit(async () => {
      await deleteTransaction(transaction.id)
      onChanged()
    })
  }

  if (form === 'open') {
    return (
      <li className="row-form">
        <TransactionForm
          accountId={transaction.accountId}
          accounts={accounts}
          categories={categories}
          transaction={transaction}
          onSaved={handleSaved}
          onCancel={() => setForm('closed')}
        />
      </li>
    )
  }

  return (
    <li className="row">
      <div>
        <p className="row-title">{title}</p>
        {detail && <p className="hint">{detail}</p>}
        {error && <p className="error" role="alert">{error}</p>}
      </div>
      <div className="row-end">
        <p className="amount">
          {incoming ? `+${formatMoney(transaction.amount)}` : formatMoney(-transaction.amount)}
        </p>
        <div className="row-actions">
          <button
            type="button"
            className="link"
            aria-label={`Edit ${title}`}
            autoFocus={form === 'closed'}
            onClick={() => setForm('open')}
          >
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
