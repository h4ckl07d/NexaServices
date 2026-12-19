import axios from 'axios'
import { createContext, useContext } from 'react'
import type { LoginRequest, RegisterRequest, UserProfile } from '../types/auth'

export type AuthStatus = 'loading' | 'authenticated' | 'anonymous' | 'error'

interface AuthContextValue {
  user: UserProfile | null
  status: AuthStatus
  errorMessage: string | null
  login: (credentials: LoginRequest) => Promise<UserProfile>
  register: (details: RegisterRequest) => Promise<UserProfile>
  logout: () => Promise<void>
  refresh: () => Promise<void>
}

export const authUserQueryKey = ['auth', 'current-user'] as const
export const AuthContext = createContext<AuthContextValue | null>(null)

export function getApiErrorMessage(error: unknown): string {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message ?? 'We could not complete that request. Please try again.'
  }
  return 'Something went wrong. Please try again.'
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside AuthProvider')
  return context
}
