import { useState } from 'react'
import { addMonths, formatMonth, today } from '../format'
import { PageHeading } from '../PageHeading'
import { SpendingList } from '../spending/SpendingList'

export function SpendingPage() {
  // Like "2026-12".
  const [month, setMonth] = useState(today().slice(0, 7))

  return (
    <main className="content narrow">
      <PageHeading title="Spending" unseen />
      <section>
        <div className="month-picker">
          <button type="button" className="link" onClick={() => setMonth(addMonths(month, -1))}>Previous</button>
          <h2 aria-live="polite">{formatMonth(month)}</h2>
          <button type="button" className="link" onClick={() => setMonth(addMonths(month, 1))}>Next</button>
        </div>
        {/* The key starts the list afresh for each month, so a slow reply can't show up under another month. */}
        <SpendingList key={month} month={month} />
      </section>
    </main>
  )
}
