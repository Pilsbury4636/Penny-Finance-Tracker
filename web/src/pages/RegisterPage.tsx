import { type SubmitEvent, useState } from 'react'
import { Field } from '../Field'
import { PageHeading } from '../PageHeading'
import { useSubmit } from '../useSubmit'
import { login, register, type User } from '../api/auth'

type RegisterPageProps = {
  onLoggedIn: (user: User) => void
  /** Called when the account was created, but logging in to it failed. */
  onLoginFailed: () => void
  onShowLogin: () => void
}

export function RegisterPage({ onLoggedIn, onLoginFailed, onShowLogin }: RegisterPageProps) {
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const { error, fieldErrors, sending, submit } = useSubmit()

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    submit(async () => {
      await register(username, email, password)
      // From here on the account exists, so trying the whole form again would only say the name is taken.
      try {
        onLoggedIn(await login(username, password))
      } catch {
        onLoginFailed()
      }
    })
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
