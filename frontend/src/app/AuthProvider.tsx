import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { api, tokenStore } from '../lib/api/client'
import type { LoginRequest, SessionUser, User } from '../lib/api/types'
import { AuthContext } from './authContext'

function sessionUserFromResponse(user: User): SessionUser {
  return {
    id: user.id,
    firstName: user.firstName,
    lastName: user.lastName,
    email: user.email,
    role: user.role,
    department: user.department,
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<SessionUser | null>(null)
  const [ready, setReady] = useState(false)
  const queryClient = useQueryClient()

  const clearAuth = useCallback(() => {
    tokenStore.set(null)
    setUser(null)
    queryClient.clear()
  }, [queryClient])

  useEffect(() => {
    let active = true
    const handleExpired = () => {
      if (active) clearAuth()
    }
    window.addEventListener('auth:expired', handleExpired)
    void (async () => {
      try {
        await api.refreshSession()
        const currentUser = await api.getCurrentUser()
        if (active) setUser(sessionUserFromResponse(currentUser))
      } catch {
        tokenStore.set(null)
      } finally {
        if (active) setReady(true)
      }
    })()
    return () => {
      active = false
      window.removeEventListener('auth:expired', handleExpired)
    }
  }, [clearAuth])

  const signIn = useCallback(async (request: LoginRequest) => {
    const result = await api.login(request)
    tokenStore.set(result.accessToken)
    try {
      const currentUser = await api.getCurrentUser()
      setUser(sessionUserFromResponse(currentUser))
    } catch (error) {
      tokenStore.set(null)
      throw error
    }
  }, [])

  const signOut = useCallback(async () => {
    try {
      await api.logout()
    } finally {
      clearAuth()
    }
  }, [clearAuth])

  const signOutAllSessions = useCallback(async () => {
    try {
      await api.logoutAllSessions()
    } finally {
      clearAuth()
    }
  }, [clearAuth])

  const value = useMemo(
    () => ({ user, ready, signIn, signOut, signOutAllSessions }),
    [user, ready, signIn, signOut, signOutAllSessions],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
