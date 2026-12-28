import { type ChangeEvent, useEffect, useState } from 'react'
import { getAccount, listAccounts, type Account } from '../api/accounts'
import { listCategories, type Category } from '../api/categories'
import { Link } from '../Link'
import { PageHeading } from '../PageHeading'
import { openBankFile, readRows, type BankFile, type Columns } from '../transactions/bankFile'
import { ImportPreview } from '../transactions/ImportPreview'
import { sampleFile } from '../transactions/sampleFile'

type ImportPageProps = {
  accountId: number
  /** Demo visitors can use a sample file. */
  demo: boolean
}

const MAX_ROWS = 1000
const MAX_BYTES = 2_000_000

/** Reads a CSV file from the bank. The file itself never leaves the browser, only the chosen transactions do. */
export function ImportPage({ accountId, demo }: ImportPageProps) {
  const [account, setAccount] = useState<Account | null>(null)
  const [accounts, setAccounts] = useState<Account[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [loadError, setLoadError] = useState<string | null>(null)
  const [file, setFile] = useState<BankFile | null>(null)
  const [fileError, setFileError] = useState<string | null>(null)
  const [flip, setFlip] = useState(false)
  // Goes up by 1 for each file, so the choices made for the last one are dropped.
  const [opened, setOpened] = useState(0)

  useEffect(() => {
    Promise.all([getAccount(accountId), listAccounts(), listCategories()])
      .then(([account, accounts, categories]) => {
        setAccount(account)
        setAccounts(accounts)
        setCategories(categories)
      })
      .catch((problem) => setLoadError(problem.message))
  }, [accountId])

  async function handleFile(event: ChangeEvent<HTMLInputElement>) {
    const chosen = event.target.files?.[0]
    if (chosen) openText(chosen.size > MAX_BYTES ? '' : await chosen.text())
  }

  function openText(text: string) {
    setFile(null)
    setFileError(null)
    const found = openBankFile(text)
    if (found === null) {
      setFileError("Penny can't find transactions in this file. Download it from your bank again, and choose CSV.")
    } else if (found.rows.length > MAX_ROWS) {
      setFileError(`This file has ${found.rows.length} rows, and Penny takes ${MAX_ROWS} at a time. Download a shorter period.`)
    } else {
      // Most rows on a card are spending. If most are above zero, this bank leaves out the minus sign.
      const amounts = readRows(found.rows, found.columns, false).read.map((row) => row.amount)
      const above = amounts.filter((amount) => amount > 0).length
      setFlip(account?.type === 'CREDIT_CARD' && found.columns.moneyIn === null && above > amounts.length / 2)
      setFile(found)
      setOpened((count) => count + 1)
    }
  }

  function setColumn(name: keyof Columns, value: string) {
    if (file) setFile({ ...file, columns: { ...file.columns, [name]: value === '' ? null : Number(value) } })
  }

  const back = <Link to={`/accounts/${accountId}`}>Back to {account?.name ?? 'the account'}</Link>
  if (account === null) {
    return (
      <main className="content">
        {back}
        {loadError ? <p className="error" role="alert">{loadError}</p> : <p className="hint">Loading…</p>}
      </main>
    )
  }

  const rows = file && readRows(file.rows, file.columns, flip)
  const labels: [keyof Columns, string][] = [
    ['date', 'Date'],
    ['description', 'Description'],
    ['amount', file?.columns.moneyIn == null ? 'Amount' : 'Money out'],
    ['moneyIn', 'Money in, if it has its own column'],
  ]

  return (
    <main className="content narrow import">
      {back}
      <PageHeading title="Import from your bank" />
      <label className="field">
        <span>CSV file for {account.name}</span>
        <input type="file" accept=".csv,text/csv" onChange={handleFile} />
        <small className="hint">On your bank's website, look for "Download" or "Export" and choose CSV.</small>
      </label>
      {demo && (
        <p>
          No bank file at hand?{' '}
          <button type="button" className="link" onClick={() => openText(sampleFile())}>Use a sample file</button>
        </p>
      )}
      {fileError && <p className="error" role="alert">{fileError}</p>}
      {file && rows && (
        <>
          <details>
            <summary>Something looks wrong? Change how the file is read</summary>
            <div className="file-settings">
              {labels.map(([name, label]) => (
                <label key={name} className="field">
                  <span>{label}</span>
                  <select value={file.columns[name] ?? ''} onChange={(event) => setColumn(name, event.target.value)}>
                    {name === 'moneyIn' && <option value="">None</option>}
                    {file.names.map((column, i) => <option key={i} value={i}>{column}</option>)}
                  </select>
                </label>
              ))}
              {file.columns.moneyIn === null && (
                <label className="tick">
                  <input type="checkbox" checked={flip} onChange={(event) => setFlip(event.target.checked)} />
                  <span>Swap money in and money out</span>
                </label>
              )}
            </div>
          </details>
          {/* The key starts the choices afresh when the rows change. */}
          <ImportPreview
            key={JSON.stringify([opened, file.columns, flip])}
            account={account}
            accounts={accounts}
            categories={categories}
            rows={rows.read}
            leftOut={rows.leftOut}
          />
        </>
      )}
    </main>
  )
}
