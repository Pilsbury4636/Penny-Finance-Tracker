import { currencySymbol, fitsMoney } from './format'

type FieldProps = {
  label: string
  type?: string
  /** An amount of money: shows the currency sign and stops at 2 decimals. */
  money?: boolean
  autoComplete?: string
  autoFocus?: boolean
  value: string
  onChange: (value: string) => void
  required?: boolean
  hint?: string
  error?: string
}

/** A labelled text box that can show an error message underneath. */
export function Field({ label, type = 'text', money = false, autoComplete, autoFocus, value, onChange, required = true, hint, error }: FieldProps) {
  const message = error ?? hint
  return (
    <label className="field">
      <span>{label}</span>
      <div className={money ? 'money' : undefined}>
        {money && <span aria-hidden="true">{currencySymbol}</span>}
        <input
          type={money ? 'number' : type}
          step={money ? '0.01' : undefined}
          autoComplete={autoComplete}
          autoFocus={autoFocus}
          value={value}
          onChange={(event) => {
            if (!money || fitsMoney(event.target.value)) onChange(event.target.value)
          }}
          aria-invalid={error !== undefined}
          required={required}
        />
      </div>
      {message && <small className={error ? 'error' : 'hint'}>{message}</small>}
    </label>
  )
}
