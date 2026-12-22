import api from './axios'
import type { UserRole } from '../types/auth'
import type { Page, TicketDetail, TicketStatus, TicketSummary } from './agent'

export type { TicketDetail, TicketStatus, TicketSummary } from './agent'

export interface AdminUser {
  id: string
  email: string
  firstName: string
  lastName: string
  phone: string | null
  enabled: boolean
  roles: UserRole[]
  createdAt: string
  updatedAt: string
}

export interface AdminDashboard {
  totalUsers: number
  activeUsers: number
  inactiveUsers: number
  customers: number
  supportAgents: number
  administrators: number
  totalInvoices: number
  draftInvoices: number
  issuedInvoices: number
  paidInvoices: number
  overdueInvoices: number
  totalDocuments: number
  totalTickets: number
  openTickets: number
  inProgressTickets: number
  resolvedTickets: number
  closedTickets: number
}

export interface AuditLog {
  id: string
  actorId: string
  eventType: string
  description: string
  ipAddress: string | null
  createdAt: string
}

export interface AdminTicketUpdate {
  agentId?: string
  status?: TicketStatus
}

export async function getDashboard() {
  return (await api.get<AdminDashboard>('/admin/dashboard')).data
}

export async function listUsers(page = 0, size = 20) {
  return (await api.get<Page<AdminUser>>('/admin/users', { params: { page, size } })).data
}

export async function listAllUsers(): Promise<AdminUser[]> {
  const size = 100
  const users: AdminUser[] = []
  for (let page = 0; page < 100; page += 1) {
    const response = await listUsers(page, size)
    users.push(...response.content)
    if (response.last) break
  }
  return users
}

export async function getUser(id: string) {
  return (await api.get<AdminUser>(`/admin/users/${id}`)).data
}

export async function updateUserStatus(id: string, enabled: boolean) {
  return (await api.put<AdminUser>(`/admin/users/${id}/status`, { enabled })).data
}

export async function updateUserRoles(id: string, roles: UserRole[]) {
  return (await api.put<AdminUser>(`/admin/users/${id}/roles`, { roles })).data
}

export async function listTickets(page = 0, size = 20) {
  return (await api.get<Page<TicketSummary>>('/admin/tickets', { params: { page, size } })).data
}

export async function getTicket(id: string) {
  return (await api.get<TicketDetail>(`/admin/tickets/${id}`)).data
}

export async function updateTicket(id: string, changes: AdminTicketUpdate) {
  return (await api.put<TicketDetail>(`/admin/tickets/${id}`, changes)).data
}

export async function listAuditLogs(page = 0, size = 20) {
  return (await api.get<Page<AuditLog>>('/admin/audit', { params: { page, size } })).data
}
