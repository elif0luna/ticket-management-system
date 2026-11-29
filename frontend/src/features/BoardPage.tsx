import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { ArrowDownToLine, GripVertical } from 'lucide-react'
import { api, ApiError } from '../lib/api/client'
import type { Ticket, TicketStatus } from '../lib/api/types'
import { useToast } from '../app/toastContext'
import { Avatar, ErrorBanner, PriorityDot, Skeleton } from '../components/Shared'
import { getTicketsForUser, statusLabel } from './ticketUtils'
import { useAuth } from '../app/authContext'

const columns: { title: string; status: TicketStatus; accepted: TicketStatus[] }[] = [
  { title: 'Open', status: 'OPEN', accepted: ['NEW', 'OPEN', 'ASSIGNED'] },
  { title: 'In progress', status: 'IN_PROGRESS', accepted: ['IN_PROGRESS'] },
  { title: 'Waiting on user', status: 'WAITING_FOR_USER', accepted: ['WAITING_FOR_USER'] },
  { title: 'Resolved', status: 'RESOLVED', accepted: ['RESOLVED'] },
]

export function BoardPage() {
  const queryClient = useQueryClient()
  const toast = useToast()
  const { user } = useAuth()
  const canManageTickets = user?.role === 'ADMIN' || user?.role === 'SUPPORT'
  const ticketsQuery = useQuery({ queryKey: ['tickets'], queryFn: () => getTicketsForUser(user) })
  const [dragging, setDragging] = useState<number | null>(null)
  const moveTicket = useMutation({
    mutationFn: ({ id, status }: { id: number; status: TicketStatus }) => api.updateTicketStatus(id, { status }),
    onMutate: async ({ id, status }) => {
      await queryClient.cancelQueries({ queryKey: ['tickets'] })
      const previous = queryClient.getQueryData<Ticket[]>(['tickets'])
      queryClient.setQueryData<Ticket[]>(['tickets'], (old) => old?.map((ticket) => ticket.id === id
        ? { ...ticket, status, updatedAt: new Date().toISOString() }
        : ticket))
      return { previous }
    },
    onError: (error, _variables, context) => {
      queryClient.setQueryData(['tickets'], context?.previous)
      toast(error instanceof ApiError ? error.message : 'The ticket status could not be changed.', 'error')
    },
    onSuccess: () => toast('Save changes'),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['tickets'] }),
  })

  const boardTickets = useMemo(() => (ticketsQuery.data ?? []).filter((ticket) =>
    !['CLOSED', 'CANCELLED'].includes(ticket.status)), [ticketsQuery.data])

  function drop(status: TicketStatus) {
    if (!canManageTickets || dragging === null) return
    const ticket = boardTickets.find((item) => item.id === dragging)
    if (ticket && ticket.status !== status) moveTicket.mutate({ id: ticket.id, status })
    setDragging(null)
  }

  if (ticketsQuery.isError) return <ErrorBanner message={ticketsQuery.error instanceof Error ? ticketsQuery.error.message : 'Tickets could not be loaded.'} />

  return <div className="page-stack">
    <div className="page-heading"><div><p className="eyebrow">Visual queue</p><h1>Ticket board</h1><p className="page-intro">{canManageTickets ? 'Move a ticket to request a status change.' : 'Browse tickets by status.'}</p></div></div>
    {moveTicket.isError && <ErrorBanner message={moveTicket.error instanceof Error ? moveTicket.error.message : 'Status change failed.'} />}
    {ticketsQuery.isLoading ? <Skeleton rows={5} /> : <div className="kanban-board">
      {columns.map((column) => {
        const cards = boardTickets.filter((ticket) => column.accepted.includes(ticket.status))
        return <section className="kanban-column" key={column.status} onDragOver={(event) => event.preventDefault()} onDrop={(event) => { event.preventDefault(); drop(column.status) }}>
          <div className="kanban-heading"><div><span className={`column-dot column-${column.status.toLowerCase()}`} /><h2>{column.title}</h2></div><span className="column-count">{cards.length}</span></div>
          <div className="kanban-cards">
            {cards.map((ticket) => <article className={`ticket-card ${dragging === ticket.id ? 'ticket-card-dragging' : ''}`} key={ticket.id}
              draggable={canManageTickets} onDragStart={() => setDragging(ticket.id)} onDragEnd={() => setDragging(null)}>
              <div className="ticket-card-top"><Link to={`/tickets/${ticket.id}`} className="ticket-key">{ticket.ticketNumber}</Link><GripVertical size={17} aria-label="Drag to change status" /></div>
              <Link to={`/tickets/${ticket.id}`} className="ticket-card-title">{ticket.title}</Link>
              <div className="ticket-card-foot"><PriorityDot priority={ticket.priority} showLabel /><span>{ticket.assignedToName ? <><Avatar name={ticket.assignedToName} size="small" />{ticket.assignedToName}</> : <span className="unassigned-count">!</span>}</span></div>
              <label className="sr-only" htmlFor={`move-${ticket.id}`}>Change status for {ticket.ticketNumber}</label>
              <select id={`move-${ticket.id}`} value={ticket.status} disabled={!canManageTickets || moveTicket.isPending} onChange={(event) => moveTicket.mutate({ id: ticket.id, status: event.target.value as TicketStatus })}>
                {['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'WAITING_FOR_USER', 'RESOLVED'].map((status) => <option value={status} key={status}>{statusLabel[status as TicketStatus]}</option>)}
              </select>
            </article>)}
            {cards.length === 0 && <div className="kanban-drop-hint"><ArrowDownToLine size={17} /><span>Drop tickets here</span></div>}
          </div>
        </section>
      })}
    </div>}
    <p className="table-api-note">The API validates ticket state transitions. A move that is not allowed by the current ticket state will roll back and show the server message.</p>
  </div>
}
