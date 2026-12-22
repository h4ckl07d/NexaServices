import axios from 'axios'
import { createContext, useCallback, useContext } from 'react'
import { useNotifications } from './notification-context'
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

export function getApiErrorMessage(error: unknown, fallback = 'We could not complete that request. Please try again.'): string {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    if (error.response?.status === 401) return 'Your session has expired. Please sign in again.'
    if (error.response?.status === 403) return 'You do not have permission to perform this action.'
    return error.response?.data?.message ?? fallback
  }
  return 'Something went wrong. Please try again.'
}

export function isUnauthorized(error: unknown): boolean {
  return axios.isAxiosError(error) && error.response?.status === 401
}

export function isForbidden(error: unknown): boolean {
  return axios.isAxiosError(error) && error.response?.status === 403
}

/** Shared error handling: refreshes auth on 401 and notifies for all API failures. */
export function useApiErrorHandler() {
  const notify = useNotifications().notify
  const { refresh } = useAuth()
  return useCallback((error: unknown) => {
    if (isUnauthorized(error)) void refresh()
    notify(getApiErrorMessage(error), 'error')
  }, [notify, refresh])
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside AuthProvider')
  return context
}
