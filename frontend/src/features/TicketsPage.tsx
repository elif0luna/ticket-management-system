import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import { Filter, ListFilter, X } from 'lucide-react'
import { api, ApiError } from '../lib/api/client'
import type { Ticket, TicketStatus } from '../lib/api/types'
import { ErrorBanner } from '../components/Shared'
import { useAuth } from '../app/authContext'
import { useToast } from '../app/toastContext'
import { useCreateTicketDialog } from '../components/CreateTicketDialogContext'
import { TicketTable } from './TicketTable'
import { getTicketsForUser, isOpen, statusLabel } from './ticketUtils'

const pageSize = 8
const emptyTickets: Ticket[] = []
const statuses: TicketStatus[] = ['NEW', 'OPEN', 'ASSIGNED', 'IN_PROGRESS', 'WAITING_FOR_USER', 'RESOLVED', 'CLOSED', 'CANCELLED']

function setParam(params: URLSearchParams, key: string, value: string) {
  if (value) params.set(key, value)
  else params.delete(key)
  params.delete('page')
  return params
}

export function TicketsPage() {
  const [params, setParams] = useSearchParams()
  const [selected, setSelected] = useState<number[]>([])
  const client = useQueryClient()
  const toast = useToast()
  const { user } = useAuth()
  const canManageTickets = user?.role === 'ADMIN' || user?.role === 'SUPPORT'
  const { show } = useCreateTicketDialog()
  const ticketsQuery = useQuery({ queryKey: ['tickets'], queryFn: () => getTicketsForUser(user) })
  const categoriesQuery = useQuery({ queryKey: ['categories'], queryFn: api.getCategories })
  const usersQuery = useQuery({ queryKey: ['users'], queryFn: api.getUsers, enabled: user?.role !== 'EMPLOYEE' })

  const updateMany = useMutation({
    mutationFn: async ({ ids, action }: { ids: number[]; action: { status?: TicketStatus; assignTo?: number } }) => {
      const actions = ids.map((id) => action.status
        ? api.updateTicketStatus(id, { status: action.status })
        : api.assignTicket(id, { supportUserId: action.assignTo! }))
      return Promise.all(actions)
    },
    onMutate: async ({ ids, action }) => {
      await client.cancelQueries({ queryKey: ['tickets'] })
      const previous = client.getQueryData<Ticket[]>(['tickets'])
      client.setQueryData<Ticket[]>(['tickets'], (old) => old?.map((ticket) => {
        if (!ids.includes(ticket.id)) return ticket
        if (action.status) return { ...ticket, status: action.status, updatedAt: new Date().toISOString() }
        const assignee = usersQuery.data?.find((person) => person.id === action.assignTo)
        return { ...ticket, assignedToId: action.assignTo ?? null, assignedToName: assignee ? `${assignee.firstName} ${assignee.lastName}` : null }
      }))
      return { previous }
    },
    onError: (error, _variables, context) => {
      client.setQueryData(['tickets'], context?.previous)
      toast(error instanceof ApiError ? error.message : 'The selected tickets could not be updated.', 'error')
    },
    onSuccess: () => {
      setSelected([])
      toast('Save changes')
    },
    onSettled: () => client.invalidateQueries({ queryKey: ['tickets'] }),
  })

  const allTickets = ticketsQuery.data ?? emptyTickets
  const filtered = useMemo(() => {
    let rows = [...allTickets]
    const search = params.get('search')?.toLowerCase().trim()
    const queue = params.get('queue')
    if (queue === 'assigned' && user) rows = rows.filter((item) => item.assignedToId === user.id)
    if (queue === 'unassigned') rows = rows.filter((item) => !item.assignedToId && isOpen(item))
    if (queue === 'open') rows = rows.filter(isOpen)
    if (search) rows = rows.filter((item) => [item.ticketNumber, item.title, item.description, item.createdByName, item.assignedToName].some((value) => value?.toLowerCase().includes(search)))
    if (params.get('status')) rows = rows.filter((item) => params.get('status')!.split(',').includes(item.status))
    if (params.get('priority')) rows = rows.filter((item) => item.priority === params.get('priority'))
    if (params.get('category')) rows = rows.filter((item) => String(item.categoryId) === params.get('category'))
    if (params.get('assignee')) rows = rows.filter((item) => params.get('assignee') === 'none' ? !item.assignedToId : String(item.assignedToId) === params.get('assignee'))
    if (params.get('reporter')) rows = rows.filter((item) => String(item.createdById) === params.get('reporter'))
    if (params.get('queue') && params.get('queue') !== 'assigned' && params.get('queue') !== 'unassigned' && params.get('queue') !== 'open') {
      rows = rows.filter((item) => item.priority === params.get('queue'))
    }
    return rows
  }, [allTickets, params, user])

  const pages = Math.max(1, Math.ceil(filtered.length / pageSize))
  const page = Math.min(Number(params.get('page') ?? 1) || 1, pages)
  const rows = filtered.slice((page - 1) * pageSize, page * pageSize)
  const filtersOn = ['status', 'priority', 'category', 'assignee', 'reporter', 'search', 'queue'].some((key) => params.has(key))

  function changeFilter(key: string, value: string) {
    setParams(setParam(new URLSearchParams(params), key, value))
    setSelected([])
  }

  function toggle(id: number) {
    setSelected((current) => current.includes(id) ? current.filter((value) => value !== id) : [...current, id])
  }

  function toggleAll() {
    const ids = rows.map((item) => item.id)
    setSelected((current) => ids.every((id) => current.includes(id))
      ? current.filter((id) => !ids.includes(id))
      : [...new Set([...current, ...ids])])
  }

  if (ticketsQuery.isError) return <ErrorBanner message={ticketsQuery.error instanceof Error ? ticketsQuery.error.message : 'Tickets could not be loaded.'} />

  return <div className="page-stack">
    <div className="page-heading">
      <div><p className="eyebrow">Your workspace</p><h1>Tickets</h1><p className="page-intro">{filtered.length} requests in this view</p></div>
      <button className="button button-danger mobile-create" onClick={show}>Create ticket</button>
    </div>
    <section className="filter-toolbar card">
      <div className="filter-title"><ListFilter size={17} /><strong>Filter</strong></div>
      <label className="filter-control"><span>Status</span><select value={params.get('status') ?? ''} onChange={(event) => changeFilter('status', event.target.value)}>
        <option value="">All statuses</option>{statuses.map((status) => <option key={status} value={status}>{statusLabel[status]}</option>)}
      </select></label>
      <label className="filter-control"><span>Priority</span><select value={params.get('priority') ?? ''} onChange={(event) => changeFilter('priority', event.target.value)}>
        <option value="">All priorities</option>{['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((priority) => <option key={priority} value={priority}>{priority[0] + priority.slice(1).toLowerCase()}</option>)}
      </select></label>
      <label className="filter-control"><span>Category</span><select value={params.get('category') ?? ''} onChange={(event) => changeFilter('category', event.target.value)}>
        <option value="">All categories</option>{categoriesQuery.data?.map((item) => <option value={item.id} key={item.id}>{item.name}</option>)}
      </select></label>
      <label className="filter-control"><span>Assignee</span><select value={params.get('assignee') ?? ''} onChange={(event) => changeFilter('assignee', event.target.value)}>
        <option value="">Anyone</option><option value="none">Unassigned</option>{usersQuery.data?.filter((item) => item.role === 'SUPPORT' || item.role === 'EMPLOYEE').map((item) => <option value={item.id} key={item.id}>{item.firstName} {item.lastName}</option>)}
      </select></label>
      <label className="filter-control"><span>Reporter</span><select value={params.get('reporter') ?? ''} onChange={(event) => changeFilter('reporter', event.target.value)}>
        <option value="">Anyone</option>{usersQuery.data?.map((item) => <option value={item.id} key={item.id}>{item.firstName} {item.lastName}</option>)}
      </select></label>
      {filtersOn && <button className="text-button clear-filter" onClick={() => { setParams(new URLSearchParams()); setSelected([]) }}><X size={15} />Clear filters</button>}
    </section>

    {canManageTickets && selected.length > 0 && <div className="bulk-bar" role="region" aria-label="Bulk actions">
      <strong>{selected.length} selected</strong>
      <label className="sr-only" htmlFor="bulk-assignee">Assign selected tickets</label>
      <select id="bulk-assignee" defaultValue="" disabled={updateMany.isPending || usersQuery.isLoading} onChange={(event) => {
        if (event.target.value) updateMany.mutate({ ids: selected, action: { assignTo: Number(event.target.value) } })
        event.target.value = ''
      }}><option value="">Assign to…</option>{usersQuery.data?.filter((person) => (person.role === 'SUPPORT' || person.role === 'EMPLOYEE') && person.status === 'ACTIVE').map((person) => <option value={person.id} key={person.id}>{person.firstName} {person.lastName} ({person.role === 'SUPPORT' ? 'Support' : 'Employee'})</option>)}</select>
      <label className="sr-only" htmlFor="bulk-status">Change selected status</label>
      <select id="bulk-status" defaultValue="" disabled={updateMany.isPending} onChange={(event) => {
        if (event.target.value) updateMany.mutate({ ids: selected, action: { status: event.target.value as TicketStatus } })
        event.target.value = ''
      }}><option value="">Change status…</option>{statuses.map((status) => <option key={status} value={status}>{statusLabel[status]}</option>)}</select>
      <button className="button button-secondary" disabled title="Changing category in bulk is not supported by the backend API">Change category</button>
      <button className="button button-secondary" disabled={updateMany.isPending} onClick={() => updateMany.mutate({ ids: selected, action: { status: 'CLOSED' } })}>Close</button>
      <button className="icon-button" aria-label="Clear selection" onClick={() => setSelected([])}><X size={18} /></button>
    </div>}

    <TicketTable tickets={rows} loading={ticketsQuery.isLoading} selected={selected} onToggle={toggle} onToggleAll={toggleAll}
      page={page} pages={pages} onPageChange={(nextPage) => setParams(setParam(new URLSearchParams(params), 'page', String(nextPage)))}
      emptyAction={<button className="button button-danger" onClick={show}>Create ticket</button>} selectable={canManageTickets} />
    {categoriesQuery.isError && <ErrorBanner message={categoriesQuery.error instanceof Error ? categoriesQuery.error.message : 'Categories could not be loaded.'} />}
    {usersQuery.isError && user?.role !== 'EMPLOYEE' && <ErrorBanner message={usersQuery.error instanceof Error ? usersQuery.error.message : 'Users could not be loaded.'} />}
    <div className="table-api-note"><Filter size={14} /> Filters run in this browser because the current list endpoint does not accept filter or pagination parameters.</div>
  </div>
}
