import { useEffect, useRef } from 'react'
import { Button } from '../forms/Button'

interface ConfirmDialogProps {
  open: boolean
  title: string
  description: string
  confirmLabel?: string
  busy?: boolean
  onConfirm: () => void
  onCancel: () => void
}

export function ConfirmDialog({ open, title, description, confirmLabel = 'Confirm', busy = false,
  onConfirm, onCancel }: ConfirmDialogProps) {
  const dialogRef = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    const dialog = dialogRef.current
    if (!dialog) return
    if (open && !dialog.open) dialog.showModal()
    if (!open && dialog.open) dialog.close()
  }, [open])

  if (!open) return null
  return <dialog ref={dialogRef} className="confirm-dialog" aria-labelledby="confirm-dialog-title"
    onCancel={(event) => { event.preventDefault(); onCancel() }}>
    <div className="confirm-dialog__content"><span className="eyebrow">Please confirm</span>
      <h2 id="confirm-dialog-title">{title}</h2><p>{description}</p>
      <div className="confirm-dialog__actions"><Button variant="secondary" onClick={onCancel} disabled={busy}>Cancel</Button>
        <Button variant="danger" onClick={onConfirm} loading={busy}>{confirmLabel}</Button></div>
    </div>
  </dialog>
}
