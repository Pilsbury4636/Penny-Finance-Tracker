import { useState } from 'react'
import { deleteCategory, type Category } from '../api/categories'
import { ApiError } from '../api/client'
import { CategoryForm } from './CategoryForm'

type CategoryRowProps = {
  category: Category
  onChanged: () => void
}

/** One line in the list. It turns into a form while it is being renamed. */
export function CategoryRow({ category, onChanged }: CategoryRowProps) {
  const [editing, setEditing] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  function handleSaved() {
    setEditing(false)
    onChanged()
  }

  async function handleDelete() {
    if (!window.confirm(`Delete "${category.name}"? This can't be undone.`)) return
    setError(null)
    setDeleting(true)

    try {
      await deleteCategory(category.id)
      onChanged()
    } catch (problem) {
      setError(problem instanceof ApiError ? problem.message : 'Something went wrong. Try again.')
      setDeleting(false)
    }
  }

  if (editing) {
    return (
      <li className="row-form">
        <CategoryForm category={category} onSaved={handleSaved} onCancel={() => setEditing(false)} />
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
        <button type="button" className="link" aria-label={`Rename ${category.name}`} onClick={() => setEditing(true)}>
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
