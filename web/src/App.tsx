import { useEffect, useState } from 'react'
import { getMe, logout, type User } from './api/auth'
import { ApiError } from './api/client'
import { LoginPage } from './pages/LoginPage'
import { RegisterPage } from './pages/RegisterPage'


export default function App() {
  const [user, setUser] = useState<User | null>(null)
  const [checking, setChecking] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [page, setPage] = useState<'login' | 'register'>('login')

  // Runs once when the page opens: the cookie may still be valid from last time.
  useEffect(() => {
    getMe()
      .then(setUser)
      .catch((problem) => {
        const notLoggedIn = problem instanceof ApiError && problem.status === 401
        if (!notLoggedIn) {
          setError(problem.message)
        }
      })
      .finally(() => setChecking(false))
  }, [])

  async function handleLogout() {
    await logout()
    setUser(null)
  }
  
  if (checking) {
    return <p className="loading">Loading…</p>
  }

  if (!user) {
    return (
      <div className="signed-out">
        <p className="brand">Finance</p>
        {error && <p className="error" role="alert">{error}</p>}
        {page === 'login' ? (
          <LoginPage onLoggedIn={setUser} onShowRegister={() => setPage('register')} />
        ) : (
          <RegisterPage onLoggedIn={setUser} onShowLogin={() => setPage('login')} />
        )}
      </div>
    )
  }

  return (
    <>
      <header className="top-bar">
        <p className="brand">Finance</p>
        <span>{user.username}</span>
        <button type="button" className="link" onClick={handleLogout}>Log out</button>
      </header>
      <main className="content">
        <h1>Accounts</h1>
        <p className="hint">Your accounts will go here.</p>
      </main>
    </>
  )
}
