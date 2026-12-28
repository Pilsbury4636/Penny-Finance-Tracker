import type { Account } from '../api/accounts'
import { formatMoney } from '../format'

/** The total, then a strip with one block for each account. What is owed has its own bar on the same scale. */
export function AccountSplit({ accounts }: { accounts: Account[] }) {
  const withMoney = accounts
    .filter((account) => account.currentBalance > 0)
    .sort((a, b) => b.currentBalance - a.currentBalance)
  const have = withMoney.reduce((sum, account) => sum + account.currentBalance, 0)
  const total = accounts.reduce((sum, account) => sum + account.currentBalance, 0)
  const owed = have - total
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
      {/* Under half a cent is only a leftover from adding decimals. */}
      {owed > 0.005 && (
        <div className="owed">
          <span style={{ width: `${(owed / scale) * 100}%` }} />
          <p>{formatMoney(owed)} owed</p>
        </div>
      )}
    </div>
  )
}
