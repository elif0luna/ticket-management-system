import { createContext, useContext } from 'react'
import type { LoginRequest, SessionUser } from '../lib/api/types'

export type AuthContextValue = {
  user: SessionUser | null
  ready: boolean
  signIn: (request: LoginRequest) => Promise<void>
  signOut: () => Promise<void>
  signOutAllSessions: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used within AuthProvider')
  return context
}
