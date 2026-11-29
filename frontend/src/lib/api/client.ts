import type {
  ApiResponse,
  AssignTicketRequest,
  Category,
  Comment,
  CreateCategoryRequest,
  CreateCommentRequest,
  CreateTicketRequest,
  CreateUserInvitationRequest,
  CreateUserRequest,
  InvitationDetails,
  LoginRequest,
  PasswordResetCompleteRequest,
  PasswordResetRequest,
  Ticket,
  TokenResponse,
  UpdateCategoryRequest,
  UpdateCategoryStatusRequest,
  UpdateTicketStatusRequest,
  UpdateUserRequest,
  UpdateUserStatusRequest,
  User,
} from './types'

const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? '/api').replace(/\/$/, '')

export class ApiError extends Error {
  readonly status: number
  readonly data: unknown

  constructor(status: number, message: string, data: unknown) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.data = data
  }
}

let accessToken: string | null = null
let refreshRequest: Promise<TokenResponse> | null = null

export const tokenStore = {
  get: () => accessToken,
  set: (token: string | null) => {
    accessToken = token
  },
}

function csrfToken(): string | null {
  const entry = document.cookie.split('; ').find((value) => value.startsWith('XSRF-TOKEN='))
  return entry ? decodeURIComponent(entry.slice('XSRF-TOKEN='.length)) : null
}

function needsBearerToken(path: string): boolean {
  return path !== '/auth/login'
    && path !== '/auth/refresh'
    && !path.startsWith('/auth/invitations/')
    && !path.startsWith('/auth/password/')
    && !path.startsWith('/auth/email-verification/')
}

async function unwrap<T>(response: Response): Promise<T> {
  let envelope: Partial<ApiResponse<T>> | null = null
  try {
    envelope = (await response.json()) as Partial<ApiResponse<T>>
  } catch {
    if (response.ok) {
      throw new ApiError(response.status, 'The server returned an unreadable response.', null)
    }
  }

  if (!response.ok || (typeof envelope?.status === 'number' && envelope.status >= 400)) {
    const message = typeof envelope?.message === 'string'
      ? envelope.message
      : `Request failed (${response.status}). Please try again.`
    throw new ApiError(typeof envelope?.status === 'number' ? envelope.status : response.status, message, envelope?.data)
  }

  if (!envelope || !('data' in envelope)) {
    throw new ApiError(response.status, 'The server response did not contain data.', null)
  }
  return envelope.data as T
}

async function request<T>(path: string, init: RequestInit = {}, retryAfterRefresh = true): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body) headers.set('Content-Type', 'application/json')
  if (accessToken && needsBearerToken(path)) headers.set('Authorization', `Bearer ${accessToken}`)

  let response: Response
  try {
    response = await fetch(`${apiBaseUrl}${path}`, {
      ...init,
      headers,
      credentials: 'include',
    })
  } catch {
    throw new ApiError(0, 'Unable to reach the server. Check your connection and try again.', null)
  }

  if (response.status === 401 && retryAfterRefresh && accessToken
      && (!path.startsWith('/auth/') || path === '/auth/logout' || path === '/auth/logout-all')) {
    try {
      await refreshAccessToken()
      return request<T>(path, init, false)
    } catch (error) {
      tokenStore.set(null)
      window.dispatchEvent(new Event('auth:expired'))
      throw error
    }
  }
  return unwrap<T>(response)
}

function refreshAccessToken(): Promise<TokenResponse> {
  if (!refreshRequest) {
    const csrf = csrfToken()
    refreshRequest = request<TokenResponse>(
      '/auth/refresh',
      {
        method: 'POST',
        headers: csrf ? { 'X-XSRF-TOKEN': csrf } : {},
      },
      false,
    ).then((tokens) => {
      tokenStore.set(tokens.accessToken)
      return tokens
    }).finally(() => {
      refreshRequest = null
    })
  }
  return refreshRequest
}

function json(method: string, body?: unknown): RequestInit {
  return {
    method,
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
  }
}

function csrfRequest(method: string): RequestInit {
  const csrf = csrfToken()
  return {
    method,
    headers: csrf ? { 'X-XSRF-TOKEN': csrf } : {},
  }
}

export const api = {
  login: (body: LoginRequest) => request<TokenResponse>('/auth/login', json('POST', body)),
  refreshSession: () => refreshAccessToken(),
  getCurrentUser: () => request<User>('/auth/me'),
  logout: () => request<null>('/auth/logout', csrfRequest('POST')),
  logoutAllSessions: () => request<null>('/auth/logout-all', csrfRequest('POST')),
  requestPasswordReset: (body: PasswordResetRequest) =>
    request<null>('/auth/password/reset/request', json('POST', body), false),
  completePasswordReset: (body: PasswordResetCompleteRequest) =>
    request<null>('/auth/password/reset/complete', json('POST', body), false),
  inspectInvitation: (token: string) =>
    request<InvitationDetails>('/auth/invitations/inspect', json('POST', { token }), false),
  acceptInvitation: (body: { token: string; password: string }) =>
    request<null>('/auth/invitations/accept', json('POST', body), false),
  requestEmailVerification: (email: string) =>
    request<null>('/auth/email-verification/request', json('POST', { email }), false),
  verifyEmail: (token: string) =>
    request<null>('/auth/email-verification/confirm', json('POST', { token }), false),
  getTickets: () => request<Ticket[]>('/tickets'),
  getMyTickets: () => request<Ticket[]>('/tickets/my'),
  getTicket: (id: number) => request<Ticket>(`/tickets/${id}`),
  createTicket: (body: CreateTicketRequest) => request<Ticket>('/tickets', json('POST', body)),
  updateTicketStatus: (id: number, body: UpdateTicketStatusRequest) =>
    request<Ticket>(`/tickets/${id}/status`, json('PUT', body)),
  assignTicket: (id: number, body: AssignTicketRequest) =>
    request<Ticket>(`/tickets/${id}/assign`, json('PUT', body)),
  cancelTicket: (id: number) => request<null>(`/tickets/${id}`, json('DELETE')),
  getComments: (ticketId: number) => request<Comment[]>(`/tickets/${ticketId}/comments`),
  addComment: (ticketId: number, body: CreateCommentRequest) =>
    request<Comment>(`/tickets/${ticketId}/comments`, json('POST', body)),
  getCategories: () => request<Category[]>('/categories'),
  createCategory: (body: CreateCategoryRequest) => request<Category>('/categories', json('POST', body)),
  updateCategory: (id: number, body: UpdateCategoryRequest) =>
    request<Category>(`/categories/${id}`, json('PUT', body)),
  setCategoryStatus: (id: number, body: UpdateCategoryStatusRequest) =>
    request<Category>(`/categories/${id}/status`, json('PUT', body)),
  getUsers: () => request<User[]>('/users'),
  getUser: (id: number) => request<User>(`/users/${id}`),
  createUser: (body: CreateUserRequest) => request<User>('/users', json('POST', body)),
  createUserInvitation: (body: CreateUserInvitationRequest) =>
    request<null>('/users/invitations', json('POST', body)),
  updateUser: (id: number, body: UpdateUserRequest) =>
    request<User>(`/users/${id}`, json('PUT', body)),
  setUserStatus: (id: number, body: UpdateUserStatusRequest) =>
    request<User>(`/users/${id}/status`, json('PATCH', body)),
}
