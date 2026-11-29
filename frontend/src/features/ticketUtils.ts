import type { SessionUser, Ticket, TicketStatus } from '../lib/api/types'
import { api } from '../lib/api/client'

export const statusLabel: Record<TicketStatus, string> = {
  NEW: 'New',
  OPEN: 'Open',
  ASSIGNED: 'Assigned',
  IN_PROGRESS: 'In progress',
  WAITING_FOR_USER: 'Waiting on user',
  RESOLVED: 'Resolved',
  CLOSED: 'Closed',
  CANCELLED: 'Cancelled',
}

export function relativeTime(value?: string | null): string {
  if (!value) return '—'
  const minutes = Math.round((new Date(value).getTime() - Date.now()) / 60_000)
  const absolute = Math.abs(minutes)
  const formatter = new Intl.RelativeTimeFormat('en', { numeric: 'auto' })
  if (absolute < 60) return formatter.format(minutes, 'minute')
  if (absolute < 1440) return formatter.format(Math.round(minutes / 60), 'hour')
  return formatter.format(Math.round(minutes / 1440), 'day')
}

export function isOpen(ticket: Ticket) {
  return !['CLOSED', 'CANCELLED'].includes(ticket.status)
}

export function getTicketsForUser(user: SessionUser | null) {
  return user?.role === 'EMPLOYEE' ? api.getMyTickets() : api.getTickets()
}

export function categoryChartData(tickets: Ticket[]) {
  const totals = new Map<string, number>()
  for (const ticket of tickets) totals.set(ticket.categoryName, (totals.get(ticket.categoryName) ?? 0) + 1)
  return [...totals.entries()].map(([category, total]) => ({ category, total }))
}

export function resolvedThisWeek(tickets: Ticket[]) {
  const weekAgo = Date.now() - 7 * 24 * 60 * 60 * 1000
  return tickets.filter((ticket) => ['RESOLVED', 'CLOSED'].includes(ticket.status) && new Date(ticket.updatedAt ?? ticket.createdAt).getTime() >= weekAgo).length
}
