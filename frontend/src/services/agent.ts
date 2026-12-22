import api from './axios'

export type TicketStatus = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED'

export interface TicketCustomer {
  id: string
  firstName: string
  lastName: string
  email: string
}

export interface TicketAgent {
  id: string
  firstName: string
  lastName: string
}

export interface TicketSummary {
  id: string
  subject: string
  status: TicketStatus
  customer: TicketCustomer
  assignedAgent: TicketAgent | null
  createdAt: string
  updatedAt: string
}

export interface TicketMessage {
  id: string
  authorId: string
  authorName: string
  body: string
  createdAt: string
}

export interface TicketDetail extends TicketSummary {
  messages: TicketMessage[]
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export async function listAssignedTickets(page = 0, size = 20) {
  return (await api.get<Page<TicketSummary>>('/agent/tickets', { params: { page, size } })).data
}

export async function getAssignedTicket(id: string) {
  return (await api.get<TicketDetail>(`/agent/tickets/${id}`)).data
}

export async function postAgentMessage(id: string, body: string) {
  return (await api.post<TicketMessage>(`/agent/tickets/${id}/messages`, { body })).data
}

export async function updateAgentStatus(id: string, status: TicketStatus) {
  return (await api.put<TicketDetail>(`/agent/tickets/${id}/status`, { status })).data
}
