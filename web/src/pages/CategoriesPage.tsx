import { useEffect, useState } from 'react'
import { AddPanel } from '../AddPanel'
import { listCategories, type Category } from '../api/categories'
import { CategoryForm } from '../categories/CategoryForm'
import { CategoryRow } from '../categories/CategoryRow'
import { PageHeading } from '../PageHeading'

export function CategoriesPage() {
  // null means "still loading". An empty list means "loaded, but there are none".
  const [categories, setCategories] = useState<Category[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  // Adding 1 makes the effect below run again, which reloads the list.
  const [reloads, setReloads] = useState(0)

  useEffect(() => {
    listCategories().then(setCategories).catch((problem) => setError(problem.message))
  }, [reloads])

  function handleChanged() {
    setError(null)
    setReloads((count) => count + 1)
  }

  return (
    <main className="content">
      <PageHeading title="Categories" />
      <div className="columns">
        <section>
          {error ? (
            <p className="error" role="alert">{error}</p>
          ) : categories === null ? (
            <p className="hint">Loading…</p>
          ) : categories.length === 0 ? (
            <p className="hint">No categories yet. Add your first one, such as Food or Rent.</p>
          ) : (
            <ul className="list">
              {categories.map((category) => (
                <CategoryRow key={category.id} category={category} onChanged={handleChanged} />
              ))}
            </ul>
          )}
        </section>
        <AddPanel label="Add category">
          {(close) => <CategoryForm onSaved={() => { close(); handleChanged() }} onCancel={close} />}
        </AddPanel>
      </div>
    </main>
  )
}
