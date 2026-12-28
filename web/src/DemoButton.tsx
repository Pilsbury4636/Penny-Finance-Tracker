import { startDemo, type User } from './api/auth'
import { navigate } from './route'
import { useSubmit } from './useSubmit'

/** Lets a visitor look around without signing up. */
export function DemoButton({ onLoggedIn }: { onLoggedIn: (user: User) => void }) {
  const { error, sending, submit } = useSubmit()

  function handleClick() {
    submit(async () => {
      onLoggedIn(await startDemo())
      navigate('/')
    })
  }

  return (
    <div className="demo">
      <button type="button" disabled={sending} onClick={handleClick}>
        {sending ? 'Starting the demo…' : 'Try the demo'}
      </button>
      <p className="hint">No sign-up. You get your own sample data for an hour.</p>
      {error && <p className="error" role="alert">{error}</p>}
    </div>
  )
}
