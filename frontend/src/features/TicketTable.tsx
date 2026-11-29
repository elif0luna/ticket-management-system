import { Link } from 'react-router-dom'
import type { ReactNode } from 'react'
import { Avatar, CategoryTag, EmptyState, Pagination, PriorityDot, Skeleton, StatusPill } from '../components/Shared'
import type { Ticket } from '../lib/api/types'
import { relativeTime } from './ticketUtils'

export function TicketTable({ tickets, loading, selected, onToggle, onToggleAll, page, pages, onPageChange, emptyAction, selectable = true }: {
  tickets: Ticket[]
  loading: boolean
  selected: number[]
  onToggle: (id: number) => void
  onToggleAll: () => void
  page: number
  pages: number
  onPageChange: (page: number) => void
  emptyAction?: ReactNode
  selectable?: boolean
}) {
  if (loading) return <div className="card table-card"><Skeleton rows={7} /></div>
  if (tickets.length === 0) return <div className="card"><EmptyState title="No tickets here yet" description="Try adjusting the filters or create a ticket to get the conversation started." action={emptyAction} /></div>
  const allSelected = tickets.length > 0 && tickets.every((ticket) => selected.includes(ticket.id))
  return <section className="card table-card">
    <div className="table-scroll">
      <table className="ticket-table">
        <thead><tr>
          {selectable && <th><input aria-label="Select all tickets on this page" type="checkbox" checked={allSelected} onChange={onToggleAll} /></th>}
          <th>Key</th><th>Summary</th><th>Priority</th><th>Status</th><th>Category</th><th>Assignee</th><th>Updated</th>
        </tr></thead>
        <tbody>
          {tickets.map((ticket) => <tr key={ticket.id}>
            {selectable && <td><input aria-label={`Select ${ticket.ticketNumber}`} type="checkbox" checked={selected.includes(ticket.id)} onChange={() => onToggle(ticket.id)} /></td>}
            <td><Link className="ticket-key" to={`/tickets/${ticket.id}`}>{ticket.ticketNumber}</Link></td>
            <td><Link className="ticket-summary" to={`/tickets/${ticket.id}`}>{ticket.title}</Link><small className="reporter-line">by {ticket.createdByName}</small></td>
            <td><PriorityDot priority={ticket.priority} /></td>
            <td><StatusPill status={ticket.status} /></td>
            <td><CategoryTag name={ticket.categoryName} /></td>
            <td><span className="assignee-cell">{ticket.assignedToName ? <Avatar name={ticket.assignedToName} size="small" /> : <span className="unassigned-count">!</span>}{ticket.assignedToName ?? 'Unassigned'}</span></td>
            <td className="updated-cell">{relativeTime(ticket.updatedAt ?? ticket.createdAt)}</td>
          </tr>)}
        </tbody>
      </table>
    </div>
    <div className="table-footer"><span>{tickets.length} result{tickets.length === 1 ? '' : 's'} on this page</span><Pagination page={page} pages={pages} onChange={onPageChange} /></div>
  </section>
}
