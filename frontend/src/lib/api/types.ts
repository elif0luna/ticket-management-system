export type ApiResponse<T> = {
  status: number
  message: string
  data: T
}

export type UserRole = 'EMPLOYEE' | 'SUPPORT' | 'ADMIN'
export type UserStatus = 'ACTIVE' | 'INACTIVE'
export type TicketPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export type TicketStatus =
  | 'NEW'
  | 'OPEN'
  | 'ASSIGNED'
  | 'IN_PROGRESS'
  | 'WAITING_FOR_USER'
  | 'RESOLVED'
  | 'CLOSED'
  | 'CANCELLED'
export type CommentVisibility = 'PUBLIC' | 'INTERNAL'

export type Ticket = {
  id: number
  ticketNumber: string
  title: string
  description: string
  priority: TicketPriority
  status: TicketStatus
  categoryId: number
  categoryName: string
  createdById: number
  createdByName: string
  assignedToId: number | null
  assignedToName: string | null
  createdAt: string
  updatedAt: string | null
}

export type Category = {
  id: number
  name: string
  active: boolean
}

export type User = {
  id: number
  firstName: string
  lastName: string
  email: string
  role: UserRole
  status: UserStatus
  emailVerified: boolean
  department: string
  createdAt: string
  updatedAt: string | null
}

export type Comment = {
  id: number
  ticketId: number
  userId: number
  userName: string
  message: string
  commentVisibility: CommentVisibility
  createdAt: string
}

export type LoginRequest = {
  email: string
  password: string
}

export type PasswordResetRequest = {
  email: string
}

export type PasswordResetCompleteRequest = {
  token: string
  newPassword: string
}

export type TokenResponse = {
  accessToken: string
  tokenType: string
  expiresIn: number
}

export type CreateTicketRequest = {
  title: string
  description: string
  priority: TicketPriority
  categoryId: number
}

export type CreateCommentRequest = {
  message: string
  commentVisibility: CommentVisibility
}

export type CreateCategoryRequest = { name: string }
export type UpdateCategoryRequest = { name: string }
export type UpdateCategoryStatusRequest = { status: boolean }
export type UpdateTicketStatusRequest = { status: TicketStatus }
export type AssignTicketRequest = { supportUserId: number }

export type CreateUserRequest = {
  firstName: string
  lastName: string
  email: string
  password: string
  role: UserRole
  department: string
  status: UserStatus
}

export type CreateUserInvitationRequest = {
  firstName: string
  lastName: string
  email: string
  role: UserRole
  department: string
}

export type InvitationDetails = {
  firstName: string
  lastName: string
  email: string
  department: string
  role: UserRole
  expiresAt: string
}

export type UpdateUserRequest = {
  firstName: string
  lastName: string
  email: string
  role: UserRole
  department: string
}

export type UpdateUserStatusRequest = { status: UserStatus }

export type SessionUser = {
  id: number
  firstName: string
  lastName: string
  email: string
  role: UserRole
  department: string
}
