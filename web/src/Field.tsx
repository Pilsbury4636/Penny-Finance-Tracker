type FieldProps = {
  label: string
  type?: string
  step?: string
  autoComplete?: string
  value: string
  onChange: (value: string) => void
  required?: boolean
  hint?: string
  error?: string
}

/** A labelled text box that can show an error message underneath. */
export function Field({ label, type = 'text', step, autoComplete, value, onChange, required = true, hint, error }: FieldProps) {
  const message = error ?? hint
  return (
    <label className="field">
      <span>{label}</span>
      <input
        type={type}
        step={step}
        autoComplete={autoComplete}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        aria-invalid={error !== undefined}
        required={required}
      />
      {message && <small className={error ? 'error' : 'hint'}>{message}</small>}
    </label>
  )
}
