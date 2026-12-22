import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import type { UserRole } from '../../types/auth'
import { Sidebar } from './Sidebar'

function renderSidebar(role: UserRole) {
  return render(<MemoryRouter><Sidebar role={role} mobileOpen={false} onClose={vi.fn()} /></MemoryRouter>)
}

describe('role-aware navigation', () => {
  it('links support agents only to support routes', () => {
    renderSidebar('SUPPORT_AGENT')

    expect(screen.getByRole('link', { name: 'Dashboard' })).toHaveAttribute('href', '/support/dashboard')
    expect(screen.getByRole('link', { name: 'Assigned tickets' })).toHaveAttribute('href', '/support/tickets')
    expect(screen.queryByRole('link', { name: /users/i })).not.toBeInTheDocument()
  })

  it('links admins to each admin workspace route', () => {
    renderSidebar('ADMIN')

    expect(screen.getByRole('link', { name: 'Dashboard' })).toHaveAttribute('href', '/admin/dashboard')
    expect(screen.getByRole('link', { name: 'Users' })).toHaveAttribute('href', '/admin/users')
    expect(screen.getByRole('link', { name: 'Support tickets' })).toHaveAttribute('href', '/admin/tickets')
    expect(screen.getByRole('link', { name: 'Settings' })).toHaveAttribute('href', '/admin/settings')
  })
})
