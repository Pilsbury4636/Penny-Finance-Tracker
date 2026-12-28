import { type SubmitEvent, useState } from 'react'
import { login, type User } from '../api/auth'
import { ApiError } from '../api/client'
import { Field } from '../Field'
import { PageHeading } from '../PageHeading'

type LoginPageProps = {
  onLoggedIn: (user: User) => void
  onShowRegister: () => void
}

export function LoginPage({ onLoggedIn, onShowRegister }: LoginPageProps) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [sending, setSending] = useState(false)

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault() // stops the browser from reloading the page
    setError(null)
    setSending(true)
    try {
      onLoggedIn(await login(username, password))
    } catch (problem) {
      setError(problem instanceof ApiError ? problem.message : 'Something went wrong. Try again.')
      setSending(false)
    }
  }

  return (
    <main>
      <PageHeading title="Log in" />
      <form onSubmit={handleSubmit}>
        <Field label="Username" autoComplete="username" value={username} onChange={setUsername} />
        <Field
          label="Password"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={setPassword}
        />
        {error && <p className="error" role="alert">{error}</p>}
        <button disabled={sending}>{sending ? 'Logging in…' : 'Log in'}</button>
      </form>
      <p className="switch">
        New here? <button type="button" className="link" onClick={onShowRegister}>Create an account</button>
      </p>
    </main>
  )
}
