import api from './axios'

export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; first: boolean; last: boolean }
export interface Invoice { id: string; reference: string; description: string; amount: number; status: 'DRAFT' | 'ISSUED' | 'PAID' | 'OVERDUE'; issuedAt: string; dueAt: string; createdAt: string }
export interface DocumentItem { id: string; displayName: string; mimeType: string; fileSize: number; createdAt: string }
export interface TicketSummary { id: string; subject: string; status: 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED'; createdAt: string; updatedAt: string }
export interface TicketMessage { id: string; authorId: string; authorName: string; body: string; createdAt: string }
export interface TicketDetail extends TicketSummary { messages: TicketMessage[] }
export interface CustomerProfile { id: string; email: string; firstName: string; lastName: string; phone: string | null; roles: string[] }
export interface PageParams { page?: number; size?: number; q?: string; status?: string }

export async function getProfile() { return (await api.get<CustomerProfile>('/users/me')).data }
export async function updateProfile(input: Pick<CustomerProfile, 'firstName' | 'lastName' | 'phone'>) { return (await api.put<CustomerProfile>('/users/me', input)).data }
export async function getInvoices(params: PageParams = {}) {
  const { q, ...rest } = params
  return (await api.get<Page<Invoice>>(q ? '/invoices/search' : '/invoices', { params: { ...rest, ...(q ? { q } : {}) } })).data
}
export async function getAllInvoices(): Promise<Invoice[]> {
  const size = 100
  const invoices: Invoice[] = []
  for (let page = 0; page < 100; page += 1) {
    const response = await getInvoices({ page, size })
    invoices.push(...response.content)
    if (response.last) break
  }
  return invoices
}
export async function getInvoice(id: string) { return (await api.get<Invoice>(`/invoices/${id}`)).data }
export async function getDocuments(page = 0, size = 20) { return (await api.get<Page<DocumentItem>>('/documents', { params: { page, size } })).data }
export async function uploadDocument(file: File) {
  const body = new FormData()
  body.append('file', file)
  return (await api.post<DocumentItem>('/documents', body)).data
}
export async function deleteDocument(id: string) { await api.delete(`/documents/${id}`) }
export async function getTickets(page = 0, size = 20) { return (await api.get<Page<TicketSummary>>('/tickets', { params: { page, size } })).data }
export async function getTicket(id: string) { return (await api.get<TicketDetail>(`/tickets/${id}`)).data }
export async function createTicket(subject: string) { return (await api.post<TicketSummary>('/tickets', { subject })).data }
export async function postTicketMessage(id: string, body: string) { return (await api.post<TicketMessage>(`/tickets/${id}/messages`, { body })).data }

function saveBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = filename
  anchor.click()
  URL.revokeObjectURL(url)
}
export async function downloadDocument(item: DocumentItem) {
  const response = await api.get(`/documents/${item.id}/download`, { responseType: 'blob' })
  saveBlob(response.data as Blob, item.displayName)
}
// The approved API has no invoice binary endpoint. Download a print-ready HTML rendition
// built from the authenticated invoice detail response instead of inventing server data.
export function downloadInvoice(invoice: Invoice) {
  const html = `<!doctype html><html><meta charset="utf-8"><title>${escapeHtml(invoice.reference)}</title><body style="font:16px Arial,sans-serif;max-width:720px;margin:48px auto;color:#202a35"><h1>Nexa Services</h1><h2>Invoice ${escapeHtml(invoice.reference)}</h2><p>${escapeHtml(invoice.description)}</p><p>Status: ${invoice.status}</p><p>Issued: ${escapeHtml(invoice.issuedAt)} &nbsp; Due: ${escapeHtml(invoice.dueAt)}</p><h2>Amount: ${new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD' }).format(invoice.amount)}</h2></body></html>`
  saveBlob(new Blob([html], { type: 'text/html;charset=utf-8' }), `${invoice.reference}.html`)
}
function escapeHtml(value: string) { return value.replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]!) }
