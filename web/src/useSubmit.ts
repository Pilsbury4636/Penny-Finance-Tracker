import { useState } from 'react'
import { ApiError } from './api/client'

/** Runs a form's or button's request, and keeps track of whether it is still busy and what went wrong. */
export function useSubmit() {
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [sending, setSending] = useState(false)

  /** After a success `sending` stays true, because the form or row is about to disappear. */
  async function submit(action: () => Promise<void>) {
    setError(null)
    setFieldErrors({})
    setSending(true)

    try {
      await action()
    } catch (problem) {
      if (problem instanceof ApiError && Object.keys(problem.fields).length > 0) {
        setFieldErrors(problem.fields)
      } else {
        setError(problem instanceof ApiError ? problem.message : 'Something went wrong. Try again.')
      }
      setSending(false)
    }
  }

  return { error, fieldErrors, sending, submit }
}
