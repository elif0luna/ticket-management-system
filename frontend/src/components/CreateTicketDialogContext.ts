import { createContext, useContext } from 'react'

export type CreateTicketContextValue = { open: boolean; show: () => void; close: () => void }
export const CreateTicketContext = createContext<CreateTicketContextValue | null>(null)

export function useCreateTicketDialog() {
  const value = useContext(CreateTicketContext)
  if (!value) throw new Error('useCreateTicketDialog must be used inside AppShell')
  return value
}
