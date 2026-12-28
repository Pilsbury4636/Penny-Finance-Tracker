import { useEffect, useState } from 'react'
import { getMe, logout, type User } from './api/auth'
import { ApiError } from './api/client'
import { AccountsPage } from './pages/AccountsPage'
import { CategoriesPage } from './pages/CategoriesPage'
import { LoginPage } from './pages/LoginPage'
import { RegisterPage } from './pages/RegisterPage'
import { SpendingPage } from './pages/SpendingPage'

type Screen = 'accounts' | 'categories' | 'spending'

export default function App() {
  const [user, setUser] = useState<User | null>(null)
  const [checking, setChecking] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [page, setPage] = useState<'login' | 'register'>('login')
  const [screen, setScreen] = useState<Screen>('accounts')
  // Counts menu clicks. A new key starts AccountsPage afresh, so "Accounts" also leaves an opened account.
  const [visits, setVisits] = useState(0)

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

  function show(next: Screen) {
    setScreen(next)
    setVisits((count) => count + 1)
  }

  async function handleLogout() {
    await logout()
    setUser(null)
    setScreen('accounts')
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
        <nav>
          <button
            type="button"
            className="link"
            aria-current={screen === 'accounts' ? 'page' : undefined}
            onClick={() => show('accounts')}
          >
            Accounts
          </button>
          <button
            type="button"
            className="link"
            aria-current={screen === 'categories' ? 'page' : undefined}
            onClick={() => show('categories')}
          >
            Categories
          </button>
          <button
            type="button"
            className="link"
            aria-current={screen === 'spending' ? 'page' : undefined}
            onClick={() => show('spending')}
          >
            Spending
          </button>
        </nav>
        <span className="username">{user.username}</span>
        <button type="button" className="link" onClick={handleLogout}>Log out</button>
      </header>
      {screen === 'accounts' ? <AccountsPage key={visits} /> : screen === 'categories' ? <CategoriesPage /> : <SpendingPage />}
    </>
  )
}
