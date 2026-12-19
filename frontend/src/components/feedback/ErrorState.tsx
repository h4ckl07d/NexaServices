import { AlertTriangle } from 'lucide-react'
import { Button } from '../forms/Button'

export function ErrorState({ title = 'We could not load this page', message,
  onRetry }: { title?: string; message: string; onRetry?: () => void }) {
  return <div className="error-state" role="alert"><span className="error-state__icon"><AlertTriangle size={20} /></span>
    <div><h2>{title}</h2><p>{message}</p>{onRetry && <Button variant="secondary" onClick={onRetry}>Try again</Button>}</div></div>
}
