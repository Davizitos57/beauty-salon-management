import { useEffect, useId, useRef, type ReactNode } from 'react'
import { Button, Card } from '@/components/ui'

interface ConfirmActionModalProps {
  open: boolean
  title: string
  description: string
  confirmLabel: string
  cancelLabel?: string
  tone: 'primary' | 'danger'
  loading?: boolean
  onConfirm: () => void
  onClose: () => void
  children?: ReactNode
}

export default function ConfirmActionModal({
  open,
  title,
  description,
  confirmLabel,
  cancelLabel = 'Voltar',
  tone,
  loading = false,
  onConfirm,
  onClose,
  children,
}: ConfirmActionModalProps) {
  const titleId = useId()
  const actionsRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    // Button não repassa ref: localiza o alvo pelo atributo data-autofocus
    actionsRef.current?.querySelector<HTMLElement>('[data-autofocus]')?.focus()
  }, [open])

  useEffect(() => {
    if (!open) return
    const previous = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.body.style.overflow = previous
    }
  }, [open])

  useEffect(() => {
    if (!open) return
    function onKeyDown(e: KeyboardEvent) {
      if (e.key === 'Escape' && !loading) onClose()
    }
    document.addEventListener('keydown', onKeyDown)
    return () => document.removeEventListener('keydown', onKeyDown)
  }, [open, loading, onClose])

  if (!open) return null

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby={titleId}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
      onClick={(e) => {
        if (e.target === e.currentTarget && !loading) onClose()
      }}
    >
      <Card className="w-full max-w-md p-6">
        <h2 id={titleId} className="font-display text-xl text-foreground">
          {title}
        </h2>
        <p className="mt-2 text-sm text-muted-foreground">{description}</p>
        {children && <div className="mt-4">{children}</div>}
        <div ref={actionsRef} className="mt-6 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <Button
            variant="outline"
            onClick={onClose}
            disabled={loading}
            data-autofocus={tone === 'danger' ? '' : undefined}
          >
            {cancelLabel}
          </Button>
          <Button
            variant={tone}
            onClick={onConfirm}
            loading={loading}
            data-autofocus={tone === 'primary' ? '' : undefined}
          >
            {confirmLabel}
          </Button>
        </div>
      </Card>
    </div>
  )
}
