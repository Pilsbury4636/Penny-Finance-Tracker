import type { MouseEvent, ReactNode } from 'react'
import { navigate } from './route'

type LinkProps = {
  to: string
  className?: string
  /** True for the menu item of the screen you are on. */
  current?: boolean
  children: ReactNode
}

/** A real link, so it can also be opened in a new tab. A plain click changes the screen without a reload. */
export function Link({ to, className = '', current = false, children }: LinkProps) {
  function handleClick(event: MouseEvent) {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return
    event.preventDefault()
    navigate(to)
  }

  return (
    <a href={to} className={`link ${className}`} aria-current={current ? 'page' : undefined} onClick={handleClick}>
      {children}
    </a>
  )
}
