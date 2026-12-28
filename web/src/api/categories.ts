import { request } from './client.ts'

/** Matches CategoryResponse in the Java code. */
export type Category = {
  id: number
  name: string
}

/** Returns all of the logged-in user's categories, sorted by name. */
export function listCategories(): Promise<Category[]> {
  return request<Category[]>('GET', '/categories')
}

/** Creates a category. */
export function createCategory(name: string): Promise<Category> {
  return request<Category>('POST', '/categories', { name })
}

/** Renames a category. The API replies with nothing. */
export function renameCategory(id: number, name: string): Promise<void> {
  return request<void>('PATCH', `/categories/${id}`, { name })
}

/** Deletes a category. The API refuses if a transaction still uses it. */
export function deleteCategory(id: number): Promise<void> {
  return request<void>('DELETE', `/categories/${id}`)
}
