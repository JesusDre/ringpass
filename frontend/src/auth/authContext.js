import { createContext, useContext } from 'react'

export const AuthContext = createContext(null)

/** { user, status: 'loading' | 'guest' | 'authenticated', login, register, logout, updateUser, replaceSession } */
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth debe usarse dentro de <AuthProvider>')
  return ctx
}
