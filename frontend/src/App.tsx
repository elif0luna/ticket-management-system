import { Navigate, Route, Routes } from 'react-router-dom'
import type { ReactNode } from 'react'
import { AdminRoute, RequireAuth } from './app/RouteGuards'
import { AppShell } from './components/Layout'
import { CategoriesAdminPage, UsersAdminPage } from './features/AdminPages'
import { BoardPage } from './features/BoardPage'
import { DashboardPage } from './features/DashboardPage'
import { LoginPage } from './features/LoginPage'
import { RegisterPage } from './features/RegisterPage'
import { EmailVerificationPage, EmailVerificationRequestPage, PasswordResetCompletePage, PasswordResetRequestPage } from './features/AuthFlowPage'
import { NotFoundPage } from './features/NotFoundPage'
import { ProfilePage } from './features/ProfilePage'
import { TicketDetailPage } from './features/TicketDetailPage'
import { TicketsPage } from './features/TicketsPage'

function ProtectedShell() {
  return <RequireAuth><AppShell /></RequireAuth>
}

function AdminOnly({ children }: { children: ReactNode }) {
  return <AdminRoute>{children}</AdminRoute>
}

export default function App() {
  return <Routes>
    <Route path="/login" element={<LoginPage />} />
    <Route path="/register" element={<RegisterPage />} />
    <Route path="/forgot-password" element={<PasswordResetRequestPage />} />
    <Route path="/request-verification" element={<EmailVerificationRequestPage />} />
    <Route path="/reset-password" element={<PasswordResetCompletePage />} />
    <Route path="/verify-email" element={<EmailVerificationPage />} />
    <Route element={<ProtectedShell />}>
      <Route index element={<Navigate to="/dashboard" replace />} />
      <Route path="/dashboard" element={<DashboardPage />} />
      <Route path="/tickets" element={<TicketsPage />} />
      <Route path="/tickets/board" element={<BoardPage />} />
      <Route path="/tickets/:id" element={<TicketDetailPage />} />
      <Route path="/profile" element={<ProfilePage />} />
      <Route path="/admin/categories" element={<AdminOnly><CategoriesAdminPage /></AdminOnly>} />
      <Route path="/admin/users" element={<AdminOnly><UsersAdminPage /></AdminOnly>} />
      <Route path="*" element={<NotFoundPage />} />
    </Route>
  </Routes>
}
