import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useCallback, type PropsWithChildren } from 'react'
import * as authService from '../services/auth'
import { AuthContext, authUserQueryKey, getApiErrorMessage, type AuthStatus } from './auth-context'
import type { LoginRequest, RegisterRequest } from '../types/auth'

export function AuthProvider({ children }: PropsWithChildren) {
  const queryClient = useQueryClient()
  const currentUser = useQuery({
    queryKey: authUserQueryKey,
    queryFn: authService.getCurrentUser,
    retry: false,
  })

  const login = useCallback(async (credentials: LoginRequest) => {
    const user = await authService.login(credentials)
    queryClient.setQueryData(authUserQueryKey, user)
    return user
  }, [queryClient])

  const register = useCallback(async (details: RegisterRequest) => {
    const user = await authService.register(details)
    queryClient.setQueryData(authUserQueryKey, user)
    return user
  }, [queryClient])

  const logout = useCallback(async () => {
    try {
      await authService.logout()
    } finally {
      queryClient.setQueryData(authUserQueryKey, null)
    }
  }, [queryClient])

  const refresh = useCallback(async () => {
    await currentUser.refetch()
  }, [currentUser])

  const user = currentUser.data ?? null
  const status: AuthStatus = currentUser.isPending
    ? 'loading'
    : currentUser.isError
      ? 'error'
      : user
        ? 'authenticated'
        : 'anonymous'

  return (
    <AuthContext.Provider value={{
      user,
      status,
      errorMessage: currentUser.error ? getApiErrorMessage(currentUser.error) : null,
      login,
      register,
      logout,
      refresh,
    }}>
      {children}
    </AuthContext.Provider>
  )
}
