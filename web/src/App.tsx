import { useEffect, useState } from 'react'
import { getMe, logout, type User } from './api/auth'
import { ApiError } from './api/client'
import { DemoButton } from './DemoButton'
import { Link } from './Link'
import { PageHeading } from './PageHeading'
import { AccountsPage } from './pages/AccountsPage'
import { CategoriesPage } from './pages/CategoriesPage'
import { ImportPage } from './pages/ImportPage'
import { LoginPage } from './pages/LoginPage'
import { RegisterPage } from './pages/RegisterPage'
import { SpendingPage } from './pages/SpendingPage'
import { TransactionsPage } from './pages/TransactionsPage'
import { navigate, usePath } from './route'

/** Picks the screen that belongs to an address. */
function Screen({ path, user }: { path: string; user: User }) {
  const accountId = /^\/accounts\/(\d+)$/.exec(path)?.[1]
  // The key starts the page afresh for each account.
  if (accountId) return <TransactionsPage key={accountId} accountId={Number(accountId)} />
  const importId = /^\/accounts\/(\d+)\/import$/.exec(path)?.[1]
  if (importId) return <ImportPage key={importId} accountId={Number(importId)} demo={user.demo} />
  if (path === '/' || path === '/accounts') return <AccountsPage />
  if (path === '/categories') return <CategoriesPage />
  if (path === '/spending') return <SpendingPage />
  return (
    <main className="content">
      <PageHeading title="Page not found" />
      <Link to="/accounts">Go to your accounts</Link>
    </main>
  )
}

export default function App() {
  const [user, setUser] = useState<User | null>(null)
  const [checking, setChecking] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [page, setPage] = useState<'login' | 'register'>('login')
  const path = usePath()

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

  function handleLoggedIn(user: User) {
    setError(null)
    setUser(user)
  }

  function handleLoginFailed() {
    setError("Your account was created, but we couldn't log you in. Log in below.")
    setPage('login')
  }

  async function handleLogout() {
    try {
      await logout()
    } catch {
      window.alert("You are still logged in, because the server didn't answer. Try logging out again.")
      return
    }
    setUser(null)
    // The next person to log in here should not land on this person's account.
    navigate('/')
  }
  
  if (checking) {
    return <p className="loading">Loading…</p>
  }

  if (!user) {
    return (
      <div className="signed-out">
        <div>
          <p className="headline">Penny</p>
          <p className="hint">See all your accounts and where your money goes.</p>
        </div>
        <DemoButton onLoggedIn={handleLoggedIn} />
        {error && <p className="error" role="alert">{error}</p>}
        {page === 'login' ? (
          <LoginPage onLoggedIn={handleLoggedIn} onShowRegister={() => { setError(null); setPage('register') }} />
        ) : (
          <RegisterPage
            onLoggedIn={handleLoggedIn}
            onLoginFailed={handleLoginFailed}
            onShowLogin={() => setPage('login')}
          />
        )}
      </div>
    )
  }

  return (
    <>
      <header className="top-bar">
        <p className="brand">Penny</p>
        <nav>
          <Link to="/accounts" current={path === '/' || path.startsWith('/accounts')}>Accounts</Link>
          <Link to="/categories" current={path === '/categories'}>Categories</Link>
          <Link to="/spending" current={path === '/spending'}>Spending</Link>
        </nav>
        <span className="username">{user.username}</span>
        <button type="button" className="link" onClick={handleLogout}>Log out</button>
      </header>
      <Screen path={path} user={user} />
    </>
  )
}
