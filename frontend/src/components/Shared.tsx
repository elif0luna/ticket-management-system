import { useState, type ReactNode } from 'react'
import { AlertCircle, Check, ChevronLeft, ChevronRight, X } from 'lucide-react'
import type { TicketPriority, TicketStatus, User } from '../lib/api/types'

export function ErrorBanner({ message, onDismiss }: { message: string; onDismiss?: () => void }) {
  return (
    <div className="error-banner" role="alert">
      <AlertCircle size={19} aria-hidden="true" />
      <span>{message}</span>
      {onDismiss && <button className="icon-button error-dismiss" aria-label="Dismiss error" onClick={onDismiss}><X size={17} /></button>}
    </div>
  )
}

export function EmptyState({ title, description, action }: { title: string; description: string; action?: ReactNode }) {
  return <div className="empty-state"><span className="empty-mark">✳</span><h2>{title}</h2><p>{description}</p>{action}</div>
}

export function Skeleton({ rows = 4 }: { rows?: number }) {
  return <div className="skeleton-list" aria-label="Loading">
    {Array.from({ length: rows }, (_, index) => <div className="skeleton-row" key={index}><i /><i /><i /></div>)}
  </div>
}

export function Avatar({ name, size = 'normal' }: { name: string; size?: 'normal' | 'small' }) {
  const initials = name.trim().split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase() || '?'
  return <span className={`avatar avatar-${size}`} aria-label={name}>{initials}</span>
}

const statusNames: Record<TicketStatus, string> = {
  NEW: 'New',
  OPEN: 'Open',
  ASSIGNED: 'Assigned',
  IN_PROGRESS: 'In progress',
  WAITING_FOR_USER: 'Waiting on user',
  RESOLVED: 'Resolved',
  CLOSED: 'Closed',
  CANCELLED: 'Cancelled',
}

export function StatusPill({ status }: { status: TicketStatus }) {
  const modifier = status === 'OPEN' ? 'status-open' : status.toLowerCase().replaceAll('_', '-')
  return <span className={`status-pill ${modifier}`}>{statusNames[status]}</span>
}

export function PriorityDot({ priority, showLabel = false }: { priority: TicketPriority; showLabel?: boolean }) {
  return <span className={`priority priority-${priority.toLowerCase()}`}>
    <i aria-hidden="true" />{showLabel && <span>{priority[0] + priority.slice(1).toLowerCase()}</span>}
  </span>
}

export function CategoryTag({ name }: { name: string }) {
  return <span className="category-tag">{name}</span>
}

export function StatCard({ label, value, detail, highlight = false }: { label: string; value: number | string; detail: string; highlight?: boolean }) {
  return <article className={`card stat-card ${highlight ? 'stat-highlight' : ''}`}>
    <p>{label}</p><strong>{value}</strong><span>{detail}</span>
  </article>
}

export function ConfirmDialog({ title, description, confirmLabel, onConfirm, onClose }: {
  title: string
  description: string
  confirmLabel: string
  onConfirm: () => void
  onClose: () => void
}) {
  return <div className="modal-backdrop" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
    <section className="dialog-card" role="dialog" aria-modal="true" aria-labelledby="confirm-title">
      <button className="icon-button dialog-close" onClick={onClose} aria-label="Close dialog"><X size={18} /></button>
      <h2 id="confirm-title">{title}</h2><p>{description}</p>
      <div className="dialog-actions"><button className="button button-secondary" onClick={onClose}>Cancel</button><button className="button button-danger" onClick={onConfirm}>{confirmLabel}</button></div>
    </section>
  </div>
}

export function Pagination({ page, pages, onChange }: { page: number; pages: number; onChange: (page: number) => void }) {
  if (pages <= 1) return null
  return <nav className="pagination" aria-label="Ticket pages">
    <button className="button button-secondary button-compact" disabled={page === 1} onClick={() => onChange(page - 1)} aria-label="Previous page"><ChevronLeft size={17} /></button>
    <span>Page <strong>{page}</strong> of {pages}</span>
    <button className="button button-secondary button-compact" disabled={page === pages} onClick={() => onChange(page + 1)} aria-label="Next page"><ChevronRight size={17} /></button>
  </nav>
}

export function UserName({ user }: { user?: User | null }) {
  return <span>{user ? `${user.firstName} ${user.lastName}` : 'Unassigned'}</span>
}

export function IconLabel({ children }: { children: ReactNode }) {
  const [checked, setChecked] = useState(false)
  return <button className="button button-secondary" onClick={() => setChecked((value) => !value)}>{checked ? <Check size={16} /> : null}{children}</button>
}
