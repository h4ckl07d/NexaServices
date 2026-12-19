import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../providers/AuthProvider'
import * as authService from '../services/auth'
import type { UserProfile } from '../types/auth'
import { RoleProtectedRoute } from './RoleProtectedRoute'

vi.mock('../services/auth', () => ({
  getCurrentUser: vi.fn(),
  login: vi.fn(), register: vi.fn(), logout: vi.fn(),
  requestPasswordReset: vi.fn(), confirmPasswordReset: vi.fn(),
}))

const customer: UserProfile = {
  id: '11111111-1111-4111-8111-111111111111',
  email: 'customer@example.test', firstName: 'Sam', lastName: 'Customer', phone: null, roles: ['CUSTOMER'],
}

function renderGuard(profile: UserProfile | null) {
  vi.mocked(authService.getCurrentUser).mockResolvedValue(profile)
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(<QueryClientProvider client={queryClient}><AuthProvider><MemoryRouter initialEntries={['/admin']}>
    <Routes>
      <Route path="/admin" element={<RoleProtectedRoute role="ADMIN"><h1>Admin workspace</h1></RoleProtectedRoute>} />
      <Route path="/customer" element={<h1>Customer workspace</h1>} />
      <Route path="/login" element={<h1>Sign in</h1>} />
    </Routes>
  </MemoryRouter></AuthProvider></QueryClientProvider>)
}

describe('RoleProtectedRoute', () => {
  beforeEach(() => vi.clearAllMocks())

  it('redirects an unauthenticated visitor to sign in', async () => {
    renderGuard(null)
    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
  })

  it('redirects a customer away from an admin route', async () => {
    renderGuard(customer)
    expect(await screen.findByRole('heading', { name: 'Customer workspace' })).toBeInTheDocument()
    await waitFor(() => expect(screen.queryByRole('heading', { name: 'Admin workspace' })).not.toBeInTheDocument())
  })
})
