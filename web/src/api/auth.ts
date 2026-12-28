import { request } from './client.ts'

/** Matches UserResponse in the Java code. */
export type User = {
  id: number
  username: string
  email: string
  createdAt: string
  /** True for a visitor of the demo. */
  demo: boolean
}

/** Returns the logged-in user. Throws an ApiError with status 401 if nobody is logged in. */
export function getMe(): Promise<User> {
  return request<User>('GET', '/users/me')
}

/** Logs in. The server puts the token in a cookie, so there is nothing to store here. */
export function login(username: string, password: string): Promise<User> {
  return request<User>('POST', '/auth/web-login', { username, password })
}

/** Logs in to a new demo user with sample data. */
export function startDemo(): Promise<User> {
  return request<User>('POST', '/auth/demo')
}

/** Creates an account, */
export function register(username: string, email: string, password: string): Promise<User> {
  return request<User>('POST', '/users', { username, email, password })
}

/** Logsout and delete the login cookie */
export function logout(): Promise<void> {
  return request<void>('POST', '/auth/logout')
}
