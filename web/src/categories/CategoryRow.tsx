import { useState } from 'react'
import { deleteCategory, type Category } from '../api/categories'
import { useSubmit } from '../useSubmit'
import { CategoryForm } from './CategoryForm'

type CategoryRowProps = {
  category: Category
  onChanged: () => void
}

/** One line in the list. It turns into a form while it is being renamed. */
export function CategoryRow({ category, onChanged }: CategoryRowProps) {
  // 'closed' means the form was just closed: the focus then goes back to the button that opened it.
  const [form, setForm] = useState<'untouched' | 'open' | 'closed'>('untouched')
  const { error, sending: deleting, submit } = useSubmit()

  function handleSaved() {
    setForm('closed')
    onChanged()
  }

  function handleDelete() {
    if (!window.confirm(`Delete "${category.name}"? This can't be undone.`)) return
    submit(async () => {
      await deleteCategory(category.id)
      onChanged()
    })
  }

  if (form === 'open') {
    return (
      <li className="row-form">
        <CategoryForm category={category} onSaved={handleSaved} onCancel={() => setForm('closed')} />
      </li>
    )
  }

  return (
    <li className="row">
      <div>
        <p className="row-title">{category.name}</p>
        {error && <p className="error" role="alert">{error}</p>}
      </div>
      <div className="row-end row-actions">
        <button
            type="button"
            className="link"
            aria-label={`Rename ${category.name}`}
            autoFocus={form === 'closed'}
            onClick={() => setForm('open')}
          >
          Rename
        </button>
        <button
          type="button"
          className="link danger"
          aria-label={`Delete ${category.name}`}
          disabled={deleting}
          onClick={handleDelete}
        >
          {deleting ? 'Deleting…' : 'Delete'}
        </button>
      </div>
    </li>
  )
}
