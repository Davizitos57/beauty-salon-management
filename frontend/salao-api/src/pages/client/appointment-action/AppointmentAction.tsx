import { useRef, useState, type ReactNode } from 'react'
import { Button, Card, Spinner } from '@/components/ui'
import { useActionPreview, useExecuteAction } from '@/hooks/useAppointmentAction'
import { getActionError } from '@/services/appointmentActionApi'
import type { AppointmentActionPreview } from '@/interfaces/AppointmentAction'
import ConfirmActionModal from './ConfirmActionModal'
import {
  actionCopy,
  errorMessage,
  formatDate,
  formatDateTime,
  formatTime,
  statusLabel,
} from './format'

function Shell({ children }: { children: ReactNode }) {
  return <section className="max-w-lg mx-auto px-4 py-12">{children}</section>
}

function Message({
  tone,
  title,
  description,
  onRetry,
  children,
}: {
  tone: 'success' | 'destructive' | 'muted'
  title: string
  description: string
  onRetry?: () => void
  children?: ReactNode
}) {
  const color =
    tone === 'success' ? 'text-success' : tone === 'destructive' ? 'text-destructive' : 'text-foreground'
  return (
    <Shell>
      <Card className="p-6">
        <h1 className={`font-display text-2xl ${color}`}>{title}</h1>
        <p className="mt-2 text-sm text-muted-foreground">{description}</p>
        {children}
        {onRetry && (
          <Button className="mt-6" variant="outline" onClick={onRetry}>
            Tentar novamente
          </Button>
        )}
      </Card>
    </Shell>
  )
}

const RETRYABLE = ['NETWORK', 'UNKNOWN']

function AppointmentSummary({ preview }: { preview: AppointmentActionPreview }) {
  const rows: [string, string][] = [
    ['Serviço', preview.serviceName],
    ['Profissional', preview.professionalName],
    ['Data', formatDate(preview.date)],
    ['Horário', `${formatTime(preview.startTime)}–${formatTime(preview.endTime)}`],
    ['Código da reserva', preview.reservationCode],
  ]
  return (
    <dl className="space-y-2 text-sm">
      {rows.map(([label, value]) => (
        <div key={label} className="flex justify-between gap-4">
          <dt className="text-muted-foreground">{label}</dt>
          <dd className="font-medium text-foreground text-right">{value}</dd>
        </div>
      ))}
    </dl>
  )
}

export default function AppointmentAction({ token }: { token: string | null }) {
  const [modalOpen, setModalOpen] = useState(true)
  const previewQuery = useActionPreview(token)
  const mutation = useExecuteAction()
  const submittingRef = useRef(false)

  if (!token) {
    const e = errorMessage('MALFORMED')
    return <Message tone="destructive" title={e.title} description={e.description} />
  }

  if (previewQuery.isPending) {
    return (
      <Shell>
        <div className="flex items-center justify-center gap-3 text-muted-foreground">
          <Spinner />
          <span>Carregando seu agendamento…</span>
        </div>
      </Shell>
    )
  }

  if (previewQuery.isError) {
    const { code, detail } = getActionError(previewQuery.error)
    const e = errorMessage(code, detail)
    return (
      <Message
        tone="destructive"
        title={e.title}
        description={e.description}
        onRetry={RETRYABLE.includes(code) ? () => void previewQuery.refetch() : undefined}
      />
    )
  }

  const preview = previewQuery.data
  const copy = actionCopy(preview.action)

  if (mutation.isSuccess) {
    return (
      <Message tone="success" title={copy.successTitle} description={copy.successDescription}>
        <p className="mt-4 text-sm text-muted-foreground">
          Código da reserva:{' '}
          <span className="font-medium text-foreground">{mutation.data.reservationCode}</span>
        </p>
        <a
          href="/"
          className="mt-6 inline-flex items-center justify-center h-10 px-5 text-sm font-medium rounded-lg bg-primary text-primary-foreground hover:opacity-90"
        >
          Ir para o site
        </a>
      </Message>
    )
  }

  if (mutation.isError) {
    const { code, detail } = getActionError(mutation.error)
    const e = errorMessage(code, detail)
    return (
      <Message
        tone="destructive"
        title={e.title}
        description={e.description}
        onRetry={
          RETRYABLE.includes(code)
            ? () => {
                submittingRef.current = false
                mutation.reset()
              }
            : undefined
        }
      />
    )
  }

  if (!preview.allowed) {
    const verb = preview.action === 'CONFIRM' ? 'confirmar' : 'cancelar'
    return (
      <Message
        tone="muted"
        title={`Não é possível ${verb} este agendamento`}
        description={`Este agendamento está com status ${statusLabel(preview.status)}.`}
      >
        <div className="mt-4">
          <AppointmentSummary preview={preview} />
        </div>
      </Message>
    )
  }

  function handleConfirm() {
    if (submittingRef.current || mutation.isPending) return
    submittingRef.current = true
    mutation.mutate(token!, {
      onSettled: () => {
        submittingRef.current = false
      },
    })
  }

  return (
    <Shell>
      <Card className="p-6">
        <h1 className="font-display text-2xl text-foreground">{copy.pageTitle}</h1>
        {preview.status === 'RESCHEDULED' && (
          <p className="mt-2 text-sm text-muted-foreground">
            O salão alterou o horário do seu atendimento. Confira o novo horário abaixo.
          </p>
        )}
        <div className="mt-4">
          <AppointmentSummary preview={preview} />
        </div>
        <p className="mt-4 text-xs text-muted-foreground">
          Link válido até {formatDateTime(preview.expiresAt)}
        </p>
        <Button
          className="mt-6 w-full"
          variant={copy.tone}
          onClick={() => setModalOpen(true)}
        >
          {copy.pageTitle}
        </Button>
      </Card>
      <ConfirmActionModal
        open={modalOpen}
        title={copy.modalTitle}
        description={copy.modalDescription}
        confirmLabel={copy.confirmLabel}
        tone={copy.tone}
        loading={mutation.isPending}
        onConfirm={handleConfirm}
        onClose={() => setModalOpen(false)}
      >
        <AppointmentSummary preview={preview} />
      </ConfirmActionModal>
    </Shell>
  )
}
