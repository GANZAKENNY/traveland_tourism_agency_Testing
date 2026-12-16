import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { authApi } from '../api/authApi'
import { getStoredAuth, onUnauthorized, storeAuth } from '../api/client'

const AuthContext = createContext(null)

function isExpired(auth) {
  return !auth?.expiresAt || new Date(auth.expiresAt).getTime() <= Date.now()
}

export function AuthProvider({ children }) {
  const navigate = useNavigate()
  const [auth, setAuth] = useState(() => {
    const stored = getStoredAuth()
    if (stored && isExpired(stored)) {
      storeAuth(null)
      return null
    }
    return stored
  })

  const clearSession = useCallback(
    (message) => {
      storeAuth(null)
      setAuth(null)
      navigate('/login', { replace: true, state: message ? { notice: message } : undefined })
    },
    [navigate],
  )

  const login = useCallback(async (credentials) => {
    const result = await authApi.login(credentials)
    const session = { token: result.token, expiresAt: result.expiresAt, user: result.user }
    storeAuth(session)
    setAuth(session)
    return session
  }, [])

  // REQ-SF49: the token is discarded on the client and the user returns to the login page
  const logout = useCallback(async () => {
    try {
      await authApi.logout()
    } catch {
      /* the token is discarded either way */
    }
    clearSession('You have been logged out.')
  }, [clearSession])

  // any 401 from a protected endpoint ends the session
  useEffect(() => {
    onUnauthorized(() => clearSession('Your session has expired. Please log in again.'))
    return () => onUnauthorized(null)
  }, [clearSession])

  // log out automatically when the token expires
  useEffect(() => {
    if (!auth) return undefined
    const ms = new Date(auth.expiresAt).getTime() - Date.now()
    const timer = setTimeout(() => clearSession('Your session has expired. Please log in again.'), Math.max(ms, 0))
    return () => clearTimeout(timer)
  }, [auth, clearSession])

  const value = useMemo(
    () => ({ user: auth?.user ?? null, isAuthenticated: !!auth, login, logout }),
    [auth, login, logout],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider')
  return ctx
}
