import { type SubmitEvent, useState } from 'react'
import { createCategory, renameCategory, type Category } from '../api/categories'
import { Field } from '../Field'
import { useSubmit } from '../useSubmit'

type CategoryFormProps = {
  /** The category to rename. Left out when adding a new one. */
  category?: Category
  onSaved: () => void
  onCancel: () => void
}

/** Adds a new category, or renames the one it is given. */
export function CategoryForm({ category, onSaved, onCancel }: CategoryFormProps) {
  const [name, setName] = useState(category?.name ?? '')
  const { error, fieldErrors, sending, submit } = useSubmit()

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    submit(async () => {
      if (category) {
        await renameCategory(category.id, name)
      } else {
        await createCategory(name)
      }
      onSaved()
    })
  }

  return (
    <form onSubmit={handleSubmit}>
      <Field
        label="Name"
        autoComplete="off"
        autoFocus
        value={name}
        onChange={setName}
        error={fieldErrors.name}
      />
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={sending}>{sending ? 'Saving…' : category ? 'Save name' : 'Add category'}</button>
      <button type="button" className="link" onClick={onCancel}>Cancel</button>
    </form>
  )
}
