import { useCallback, useState } from 'react'

// Page-level success / error banner.
export function useNotice() {
  const [notice, setNotice] = useState(null)
  const success = useCallback((message) => setNotice({ type: 'success', message }), [])
  const error = useCallback((e) => setNotice({ type: 'error', message: e?.message ?? String(e) }), [])
  const clear = useCallback(() => setNotice(null), [])
  return { notice, success, error, clear }
}
