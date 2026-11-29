import { useCallback, useMemo, useState, type ReactNode } from 'react'
import { Check, X } from 'lucide-react'
import { ToastContext, type ToastKind } from './toastContext'

type ToastMessage = { id: number; text: string; kind: ToastKind }

export function ToastProvider({ children }: { children: ReactNode }) {
  const [messages, setMessages] = useState<ToastMessage[]>([])
  const toast = useCallback((text: string, kind: ToastMessage['kind'] = 'success') => {
    const id = Date.now() + Math.random()
    setMessages((current) => [...current, { id, text, kind }])
    window.setTimeout(() => setMessages((current) => current.filter((item) => item.id !== id)), 4200)
  }, [])
  const value = useMemo(() => ({ toast }), [toast])

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div className="toast-stack" aria-live="polite" aria-atomic="false">
        {messages.map((item) => (
          <div className={`toast toast-${item.kind}`} key={item.id} role={item.kind === 'error' ? 'alert' : 'status'}>
            {item.kind === 'success' ? <Check size={18} aria-hidden="true" /> : <X size={18} aria-hidden="true" />}
            <span>{item.text}</span>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}
