import { type SubmitEvent, useState } from 'react'
import { login, type User } from '../api/auth'
import { Field } from '../Field'
import { PageHeading } from '../PageHeading'
import { useSubmit } from '../useSubmit'

type LoginPageProps = {
  onLoggedIn: (user: User) => void
  onShowRegister: () => void
}

export function LoginPage({ onLoggedIn, onShowRegister }: LoginPageProps) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const { error, sending, submit } = useSubmit()

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault() // stops the browser from reloading the page
    submit(async () => {
      onLoggedIn(await login(username, password))
    })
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
