import { type SubmitEvent, useState } from 'react'
import { createCategory, renameCategory, setBudget, type Category } from '../api/categories'
import { Field } from '../Field'
import { useSubmit } from '../useSubmit'

type CategoryFormProps = {
  /** The category to change. Left out when adding a new one. */
  category?: Category
  onSaved: () => void
  onCancel: () => void
}

/** Adds a new category, or changes the one it is given. */
export function CategoryForm({ category, onSaved, onCancel }: CategoryFormProps) {
  const oldBudget = category?.monthlyBudget?.toFixed(2) ?? ''
  const [name, setName] = useState(category?.name ?? '')
  const [budget, setBudgetText] = useState(oldBudget)
  const { error, fieldErrors, sending, submit } = useSubmit()

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    submit(async () => {
      if (category) {
        if (name !== category.name) await renameCategory(category.id, name)
        if (budget !== oldBudget) await setBudget(category.id, budget || null)
      } else {
        await createCategory(name, budget || null)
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
      <Field
        label="Monthly budget"
        money
        autoComplete="off"
        required={false}
        value={budget}
        onChange={setBudgetText}
        hint="Leave empty for no budget"
        error={fieldErrors.monthlyBudget}
      />
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={sending}>{sending ? 'Saving…' : category ? 'Save' : 'Add category'}</button>
      <button type="button" className="link" disabled={sending} onClick={onCancel}>Cancel</button>
    </form>
  )
}
