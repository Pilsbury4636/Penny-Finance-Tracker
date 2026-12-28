import type { Account } from '../api/accounts'
import { formatMoney, sumMoney } from '../format'

/** The total, then a strip with one block for each account. What is owed has its own bar on the same scale. */
export function AccountSplit({ accounts }: { accounts: Account[] }) {
  const withMoney = accounts
    .filter((account) => account.currentBalance > 0)
    .sort((a, b) => b.currentBalance - a.currentBalance)
  const have = sumMoney(withMoney.map((account) => account.currentBalance))
  const total = sumMoney(accounts.map((account) => account.currentBalance))
  const owed = sumMoney([have, -total])
  // The longer of the two is full width.
  const scale = Math.max(have, owed)

  return (
    <div className="split">
      <p className="hint">{total < 0 ? 'Overall, you owe' : 'You have'}</p>
      <p className="headline">{formatMoney(Math.abs(total))}</p>
      {/* Hidden from screen readers: the list below has the same amounts in words. */}
      {have > 0 && (
        <div className="strip" style={{ width: `${(have / scale) * 100}%` }} aria-hidden="true">
          {withMoney.map((account) => (
            <span
              key={account.id}
              data-type={account.type}
              style={{ flexGrow: account.currentBalance / have }}
              title={`${account.name}: ${formatMoney(account.currentBalance)}`}
            />
          ))}
        </div>
      )}
      {owed > 0 && (
        <div className="owed">
          <span style={{ width: `${(owed / scale) * 100}%` }} />
          <p>{formatMoney(owed)} owed</p>
        </div>
      )}
    </div>
  )
}
