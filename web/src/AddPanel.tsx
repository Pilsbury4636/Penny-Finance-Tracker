import { type ReactNode, useState } from 'react'

type AddPanelProps = {
  /** Such as "Add account". On the button, and then above the form. */
  label: string
  /** Another way to add, shown under the button. */
  other?: ReactNode
  /** Returns the form. It gets a function that closes the panel. */
  children: (close: () => void) => ReactNode
}

/** A button that turns into a form when it is pressed. */
export function AddPanel({ label, other, children }: AddPanelProps) {
  const [state, setState] = useState<'untouched' | 'open' | 'closed'>('untouched')

  return (
    <section className="add">
      {state === 'open' ? (
        <>
          <h2>{label}</h2>
          {children(() => setState('closed'))}
        </>
      ) : (
        <>
          {/* After closing, the focus goes back to the button instead of getting lost. */}
          <button type="button" autoFocus={state === 'closed'} onClick={() => setState('open')}>{label}</button>
          {other}
        </>
      )}
    </section>
  )
}
