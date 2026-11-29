import { useEffect, useMemo, useState } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import {
  Bell, ChevronDown, ChevronLeft, ChevronRight, CircleUserRound, ClipboardList, Layers3,
  LifeBuoy, LogOut, Menu, Plus, Search, Settings2, Users,
} from 'lucide-react'
import { useAuth } from '../app/authContext'
import { useToast } from '../app/toastContext'
import { useQuery } from '@tanstack/react-query'
import { Avatar, ErrorBanner } from './Shared'
import { CreateTicketModal } from '../features/CreateTicketModal'
import { CreateTicketContext } from './CreateTicketDialogContext'
import { getTicketsForUser } from '../features/ticketUtils'

const ticketQueues = [
  { label: 'Assigned to me', to: '/tickets?queue=assigned', icon: CircleUserRound },
  { label: 'Unassigned', to: '/tickets?queue=unassigned', icon: LifeBuoy },
  { label: 'High priority', to: '/tickets?priority=HIGH', icon: Settings2 },
  { label: 'All open', to: '/tickets?queue=open', icon: ClipboardList },
]

function Sidebar({ collapsed, mobileOpen, closeMobile, toggle }: {
  collapsed: boolean
  mobileOpen: boolean
  closeMobile: () => void
  toggle: () => void
}) {
  const { user } = useAuth()
  const location = useLocation()
  const navClass = ({ isActive }: { isActive: boolean }) => `nav-link ${isActive ? 'active' : ''}`
  function queueClass(to: string) {
    const [path, query] = to.split('?')
    const target = new URLSearchParams(query)
    const current = new URLSearchParams(location.search)
    const active = location.pathname === path && [...target.entries()].every(([key, value]) => current.get(key) === value)
    return `nav-link ${active ? 'active' : ''}`
  }
  return <>
    {mobileOpen && <button className="mobile-scrim" aria-label="Close navigation" onClick={closeMobile} />}
    <aside className={`sidebar ${collapsed ? 'sidebar-collapsed' : ''} ${mobileOpen ? 'sidebar-mobile-open' : ''}`}>
      <div className="brand-row">
        <span className="brand-icon"><LifeBuoy size={20} /></span>
        {!collapsed && <div className="brand-name"><strong>Kindred</strong><small>Support desk</small></div>}
        <button className="icon-button sidebar-collapse" onClick={toggle} aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}>
          {collapsed ? <ChevronRight size={17} /> : <ChevronLeft size={17} />}
        </button>
      </div>
      <nav className="sidebar-nav" aria-label="Main navigation">
        <p className="nav-group-label">{!collapsed && 'Queues'}</p>
        {ticketQueues.map(({ label, to, icon: Icon }) => <Link key={label} to={to} className={queueClass(to)} onClick={closeMobile} title={collapsed ? label : undefined}>
          <Icon size={18} /><span>{label}</span>
        </Link>)}
        <p className="nav-group-label">{!collapsed && 'Views'}</p>
        <Link to="/tickets" className={`nav-link ${location.pathname === '/tickets' && !location.search ? 'active' : ''}`} onClick={closeMobile} title={collapsed ? 'List' : undefined}><ClipboardList size={18} /><span>List</span></Link>
        <NavLink to="/tickets/board" end className={navClass} onClick={closeMobile} title={collapsed ? 'Board' : undefined}><Layers3 size={18} /><span>Board</span></NavLink>
        <p className="nav-group-label">{!collapsed && 'Manage'}</p>
        {user?.role === 'ADMIN' && <>
          <NavLink to="/admin/categories" className={navClass} onClick={closeMobile} title={collapsed ? 'Categories' : undefined}><Settings2 size={18} /><span>Categories</span></NavLink>
          <NavLink to="/admin/users" className={navClass} onClick={closeMobile} title={collapsed ? 'Users' : undefined}><Users size={18} /><span>Users</span></NavLink>
        </>}
        <NavLink to="/profile" className={navClass} onClick={closeMobile} title={collapsed ? 'Profile' : undefined}><CircleUserRound size={18} /><span>Profile</span></NavLink>
      </nav>
      {!collapsed && <div className="sidebar-foot"><span className="foot-mark">✳</span><p>Good work deserves<br />good support.</p></div>}
    </aside>
  </>
}

function TopBar({ openCreate, openMenu }: { openCreate: () => void; openMenu: () => void }) {
  const navigate = useNavigate()
  const { user, signOut } = useAuth()
  const toast = useToast()
  const [search, setSearch] = useState('')
  const [menuOpen, setMenuOpen] = useState(false)
  const [noticeOpen, setNoticeOpen] = useState(false)
  const tickets = useQuery({ queryKey: ['tickets'], queryFn: () => getTicketsForUser(user) })
  const unassigned = tickets.data?.filter((ticket) => !ticket.assignedToId && !['CLOSED', 'CANCELLED'].includes(ticket.status)).length ?? 0

  useEffect(() => {
    const handler = (event: KeyboardEvent) => {
      if (event.key === '/' && !['INPUT', 'TEXTAREA', 'SELECT'].includes((event.target as HTMLElement).tagName)) {
        event.preventDefault()
        document.getElementById('global-search')?.focus()
      }
      if (event.key === 'Escape') {
        setMenuOpen(false)
        setNoticeOpen(false)
      }
    }
    window.addEventListener('keydown', handler)
    return () => window.removeEventListener('keydown', handler)
  }, [])

  function submitSearch(event: React.FormEvent) {
    event.preventDefault()
    navigate(`/tickets?search=${encodeURIComponent(search.trim())}`)
  }

  async function signOutCurrent() {
    try {
      await signOut()
      toast('Signed out')
    } catch (error) {
      toast(error instanceof Error ? error.message : 'Could not end this session.', 'error')
    } finally {
      navigate('/login', { replace: true })
      setMenuOpen(false)
    }
  }

  return <>
    <header className="topbar">
    <button className="icon-button mobile-menu-button" onClick={openMenu} aria-label="Open navigation"><Menu size={21} /></button>
    <form className="search-box" onSubmit={submitSearch} role="search">
      <Search size={18} aria-hidden="true" />
      <input id="global-search" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search tickets…" aria-label="Search tickets" />
      <kbd>/</kbd>
    </form>
    <div className="topbar-actions">
      <button className="button button-danger create-top-button" onClick={openCreate}><Plus size={17} />Create ticket</button>
      <div className="topbar-popover-wrap">
        <button className="icon-button notification-button" aria-label={`Notifications, ${unassigned} unassigned`} aria-expanded={noticeOpen} onClick={() => setNoticeOpen(!noticeOpen)}>
          <Bell size={19} />{unassigned > 0 && <span className="notification-dot" />}
        </button>
        {noticeOpen && <div className="popover notification-popover"><strong>Queue update</strong><p>{unassigned} tickets need an assignee.</p><button className="text-button" onClick={() => { navigate('/tickets?queue=unassigned'); setNoticeOpen(false) }}>Review unassigned</button></div>}
      </div>
      <div className="topbar-popover-wrap">
        <button className="profile-menu-trigger" aria-expanded={menuOpen} onClick={() => setMenuOpen(!menuOpen)}>
          <Avatar name={user?.email ?? 'Guest'} size="small" /><span className="profile-trigger-name">{user?.email.split('@')[0] ?? 'Account'}</span><ChevronDown size={15} />
        </button>
        {menuOpen && <div className="popover profile-popover">
          <button onClick={() => { navigate('/profile'); setMenuOpen(false) }}><CircleUserRound size={16} />Profile</button>
          <button onClick={() => void signOutCurrent()}><LogOut size={16} />Sign out</button>
        </div>}
      </div>
    </div>
    </header>
    {tickets.isError && <div className="topbar-error"><ErrorBanner message={tickets.error instanceof Error ? tickets.error.message : 'Notifications could not be loaded.'} /></div>}
  </>
}

export function AppShell() {
  const [collapsed, setCollapsed] = useState(false)
  const [mobileOpen, setMobileOpen] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const createContext = useMemo(() => ({
    open: createOpen,
    show: () => setCreateOpen(true),
    close: () => setCreateOpen(false),
  }), [createOpen])

  return <CreateTicketContext.Provider value={createContext}>
    <div className={`app-shell ${collapsed ? 'shell-collapsed' : ''}`}>
      <Sidebar collapsed={collapsed} mobileOpen={mobileOpen} closeMobile={() => setMobileOpen(false)} toggle={() => setCollapsed(!collapsed)} />
      <div className="shell-main">
        <TopBar openCreate={() => setCreateOpen(true)} openMenu={() => setMobileOpen(true)} />
        <main className="page-main"><Outlet /></main>
      </div>
      <CreateTicketModal />
    </div>
  </CreateTicketContext.Provider>
}
