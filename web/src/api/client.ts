/** An error reply from the API. `fields` says what is wrong with each form field, if the API told us. */
export class ApiError extends Error {
  status: number
  fields: Record<string, string>

  constructor(status: number, message: string, fields: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.fields = fields
  }
}

type Method = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

/**
 * Sends a request to the API and returns the JSON reply as a T.
 * The browser adds the login cookie by itself. The server only accepts it with the X-Requested-With header.
 */
export async function request<T>(method: Method, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { 'X-Requested-With': 'finance-web' }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }

  let response: Response
  try {
    response = await fetch(`/api${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, "Can't reach the server. Check your connection and try again.")
  }

  // The login has ended: reloading makes App show the login page. These two paths handle a 401 themselves.
  if (response.status === 401 && path !== '/users/me' && path !== '/auth/web-login') {
    window.location.reload()
  }

  if (!response.ok) {
    // An error from something other than our API, such as a stopped server, may not be JSON.
    const problem = await response.json().catch(() => null)
    throw new ApiError(
      response.status,
      problem?.detail ?? 'The server is not responding properly. Try again in a moment.',
      problem?.errors ?? {},
    )
  }

  // 204 No Content has no body to read.
  return response.status === 204 ? (undefined as T) : response.json()
}
