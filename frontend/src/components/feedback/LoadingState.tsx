import { LoaderCircle } from 'lucide-react'

export function LoadingState({ label = 'Loading your workspace' }: { label?: string }) {
  return <div className="state-panel" role="status"><LoaderCircle className="state-panel__spinner" size={24} />
    <span>{label}</span></div>
}
