import { useEffect, useRef } from 'react'

type PageHeadingProps = {
  title: string
  /** For a screen where a big number says it all. Screen readers still read the title. */
  unseen?: boolean
}

/** The h1 of a screen. It also names the browser tab, and takes the focus so screen readers announce the new screen. */
export function PageHeading({ title, unseen = false }: PageHeadingProps) {
  const heading = useRef<HTMLHeadingElement>(null)

  useEffect(() => {
    document.title = `${title} · Finance`
  }, [title])

  useEffect(() => heading.current?.focus(), [])

  return <h1 ref={heading} tabIndex={-1} className={unseen ? 'unseen' : undefined}>{title}</h1>
}
