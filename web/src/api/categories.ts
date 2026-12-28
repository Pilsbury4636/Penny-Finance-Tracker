import { request } from './client.ts'

/** Matches CategoryResponse in the Java code. */
export type Category = {
  id: number
  name: string
  /** What the user wants to spend on it each month. Null means no budget. */
  monthlyBudget: number | null
}

/** Returns all of the logged-in user's categories, sorted by name. */
export function listCategories(): Promise<Category[]> {
  return request<Category[]>('GET', '/categories')
}

/** Creates a category. A budget of null means none. */
export function createCategory(name: string, monthlyBudget: string | null): Promise<Category> {
  return request<Category>('POST', '/categories', { name, monthlyBudget })
}

/** Renames a category. The API replies with nothing. */
export function renameCategory(id: number, name: string): Promise<void> {
  return request<void>('PATCH', `/categories/${id}`, { name })
}

/** Sets the monthly budget, or takes it away with null. The API replies with nothing. */
export function setBudget(id: number, monthlyBudget: string | null): Promise<void> {
  return request<void>('PUT', `/categories/${id}/budget`, { monthlyBudget })
}

/** Deletes a category. The API refuses if a transaction still uses it. */
export function deleteCategory(id: number): Promise<void> {
  return request<void>('DELETE', `/categories/${id}`)
}
