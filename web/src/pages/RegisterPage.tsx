import { type SubmitEvent, useState } from 'react'
import { Field } from '../Field'
import { PageHeading } from '../PageHeading'
import { login, register, type User } from '../api/auth'
import { ApiError } from '../api/client'

type RegisterPageProps = {
  onLoggedIn: (user: User) => void
  onShowLogin: () => void
}

export function RegisterPage({ onLoggedIn, onShowLogin }: RegisterPageProps) {
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [sending, setSending] = useState(false)

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    // Register and catch any errors when registering
    setError(null)
    setFieldErrors({})
    setSending(true)
    
    try {
      await register(username, email, password)
      onLoggedIn(await login(username, password))
    } catch (problem) {
      if (problem instanceof ApiError && Object.keys(problem.fields).length > 0) {
        setFieldErrors(problem.fields)
      } else {
        setError(problem instanceof ApiError ? problem.message : 'Something went wrong. Try again.')
      }
      setSending(false)
    }
  }

  return (
    <main>
      <PageHeading title="Create an account" />
      <form onSubmit={handleSubmit}>
        <Field
          label="Username"
          autoComplete="username"
          value={username}
          onChange={setUsername}
          hint="3 to 30 characters"
          error={fieldErrors.username}
        />
        <Field
          label="Email"
          type="email"
          autoComplete="email"
          value={email}
          onChange={setEmail}
          error={fieldErrors.email}
        />
        <Field
          label="Password"
          type="password"
          autoComplete="new-password"
          value={password}
          onChange={setPassword}
          hint="12 to 72 characters"
          error={fieldErrors.password}
        />
        {error && <p className="error" role="alert">{error}</p>}
        <button disabled={sending}>{sending ? 'Creating account…' : 'Create account'}</button>
      </form>
      <p className="switch">
        Already have an account? <button type="button" className="link" onClick={onShowLogin}>Log in</button>
      </p>
    </main>
  )
}
