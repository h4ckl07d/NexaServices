import { useCallback, useState, type PropsWithChildren } from 'react'
import { CircleCheck, CircleX, Info, X } from 'lucide-react'
import { NotificationContext, type NotificationTone } from './notification-context'
interface Notification { id: number; message: string; tone: NotificationTone }

export function NotificationProvider({ children }: PropsWithChildren) {
  const [notifications, setNotifications] = useState<Notification[]>([])
  const notify = useCallback((message: string, tone: NotificationTone = 'info') => {
    const id = Date.now() + Math.random()
    setNotifications((current) => [...current, { id, message, tone }])
    window.setTimeout(() => setNotifications((current) => current.filter((item) => item.id !== id)), 5000)
  }, [])
  const dismiss = (id: number) => setNotifications((current) => current.filter((item) => item.id !== id))

  return (
    <NotificationContext.Provider value={{ notify }}>
      {children}
      <div className="toast-region" aria-live="polite" aria-relevant="additions">
        {notifications.map((item) => {
          const Icon = item.tone === 'success' ? CircleCheck : item.tone === 'error' ? CircleX : Info
          return (
            <div className={`toast toast--${item.tone}`} key={item.id} role={item.tone === 'error' ? 'alert' : 'status'}>
              <Icon size={18} aria-hidden="true" />
              <span>{item.message}</span>
              <button className="toast__dismiss" aria-label="Dismiss notification" onClick={() => dismiss(item.id)}>
                <X size={16} />
              </button>
            </div>
          )
        })}
      </div>
    </NotificationContext.Provider>
  )
}
