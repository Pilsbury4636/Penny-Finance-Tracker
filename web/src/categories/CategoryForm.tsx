import { type SubmitEvent, useState } from 'react'
import { createCategory, renameCategory, type Category } from '../api/categories'
import { ApiError } from '../api/client'
import { Field } from '../Field'

type CategoryFormProps = {
  /** The category to rename. Left out when adding a new one. */
  category?: Category
  onSaved: () => void
  onCancel?: () => void
}

/** Adds a new category, or renames the one it is given. */
export function CategoryForm({ category, onSaved, onCancel }: CategoryFormProps) {
  const [name, setName] = useState(category?.name ?? '')
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [sending, setSending] = useState(false)

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setFieldErrors({})
    setSending(true)

    try {
      if (category) {
        await renameCategory(category.id, name)
      } else {
        await createCategory(name)
      }
      onSaved()
      setName('')
    } catch (problem) {
      if (problem instanceof ApiError && Object.keys(problem.fields).length > 0) {
        setFieldErrors(problem.fields)
      } else {
        setError(problem instanceof ApiError ? problem.message : 'Something went wrong. Try again.')
      }
    } finally {
      setSending(false)
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <Field
        label="Name"
        autoComplete="off"
        autoFocus={category !== undefined}
        value={name}
        onChange={setName}
        error={fieldErrors.name}
      />
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={sending}>{sending ? 'Saving…' : category ? 'Save name' : 'Add category'}</button>
      {onCancel && <button type="button" className="link" onClick={onCancel}>Cancel</button>}
    </form>
  )
}
