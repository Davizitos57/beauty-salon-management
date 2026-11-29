import { useState, type ReactNode } from 'react'
import { Button, Card, Spinner, Textarea } from '@/components/ui'
import { useReviewForm } from '@/hooks/useReviewForm'
import { useCreateReview } from '@/hooks/useCreateReview'
import { getReviewError, type ReviewErrorKind } from '@/services/reviewApi'
import type { ReviewForm } from '@/interfaces/Review'
import { formatDate, formatTime } from '../appointment-action/format'

const MAX_COMMENT = 1000

const ERROR_COPY: Record<ReviewErrorKind, { title: string; description: string }> = {
  INVALID: { title: 'Link inválido', description: 'Este link de avaliação não é válido.' },
  EXPIRED: {
    title: 'Link expirado',
    description: 'Este link expirou. Entre em contato com o salão informando o código da reserva.',
  },
  STALE: {
    title: 'Link desatualizado',
    description: 'Este link não vale mais porque o agendamento foi alterado.',
  },
  ALREADY_REVIEWED: {
    title: 'Você já avaliou este atendimento',
    description: 'Obrigada! Sua avaliação já foi registrada.',
  },
  UNAVAILABLE: {
    title: 'Avaliação ainda não disponível',
    description: 'Você poderá avaliar assim que o atendimento for realizado.',
  },
  NETWORK: {
    title: 'Sem conexão',
    description: 'Não foi possível falar com o servidor. Verifique sua conexão e tente novamente.',
  },
  UNKNOWN: {
    title: 'Algo deu errado',
    description: 'Não foi possível concluir a operação. Tente novamente.',
  },
}

function Shell({ children }: { children: ReactNode }) {
  return <section className="max-w-lg mx-auto px-4 py-12">{children}</section>
}

function Message({
  title,
  description,
  tone = 'muted',
  onRetry,
  children,
}: {
  title: string
  description: string
  tone?: 'success' | 'destructive' | 'muted'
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

function Summary({ form }: { form: ReviewForm }) {
  const rows: [string, string][] = [
    ['Serviço', form.serviceName],
    ['Profissional', form.professionalName],
    ['Data', formatDate(form.date)],
    ['Horário', formatTime(form.startTime)],
    ['Código da reserva', form.reservationCode],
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

function StarPicker({ value, onChange }: { value: number; onChange: (n: number) => void }) {
  return (
    <div className="flex gap-1" role="group" aria-label="Nota">
      {[1, 2, 3, 4, 5].map((n) => (
        <button
          key={n}
          type="button"
          aria-label={`${n} ${n === 1 ? 'estrela' : 'estrelas'}`}
          aria-pressed={value === n}
          onClick={() => onChange(n)}
          className="p-1"
        >
          <svg
            className={`size-8 ${n <= value ? 'text-warning' : 'text-border'}`}
            fill="currentColor"
            viewBox="0 0 20 20"
          >
            <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
          </svg>
        </button>
      ))}
    </div>
  )
}

export default function ReviewPage({ token }: { token: string | null }) {
  const [nota, setNota] = useState(0)
  const [comentario, setComentario] = useState('')
  const formQuery = useReviewForm(token)
  const mutation = useCreateReview()

  if (!token) {
    const e = ERROR_COPY.INVALID
    return <Message tone="destructive" title={e.title} description={e.description} />
  }

  if (formQuery.isPending) {
    return (
      <Shell>
        <div className="flex items-center justify-center gap-3 text-muted-foreground">
          <Spinner />
          <span>Carregando seu atendimento…</span>
        </div>
      </Shell>
    )
  }

  if (formQuery.isError) {
    const { kind, detail } = getReviewError(formQuery.error)
    const e = ERROR_COPY[kind]
    return (
      <Message
        tone="destructive"
        title={e.title}
        description={detail ?? e.description}
        onRetry={kind === 'NETWORK' || kind === 'UNKNOWN' ? () => void formQuery.refetch() : undefined}
      />
    )
  }

  const form = formQuery.data

  if (mutation.isSuccess) {
    return (
      <Message
        tone="success"
        title="Obrigada pela avaliação!"
        description="Sua opinião ajuda o salão a melhorar sempre."
      >
        <a
          href="/"
          className="mt-6 inline-flex items-center justify-center h-10 px-5 text-sm font-medium rounded-lg bg-primary text-primary-foreground hover:opacity-90"
        >
          Ir para o site
        </a>
      </Message>
    )
  }

  const submitError = mutation.isError ? getReviewError(mutation.error) : null
  if (form.alreadyReviewed || submitError?.kind === 'ALREADY_REVIEWED') {
    const e = ERROR_COPY.ALREADY_REVIEWED
    return (
      <Message title={e.title} description={e.description}>
        <div className="mt-4">
          <Summary form={form} />
        </div>
      </Message>
    )
  }

  if (!form.allowed) {
    const e = ERROR_COPY.UNAVAILABLE
    return <Message title={e.title} description={e.description} />
  }

  const submit = () => {
    if (nota < 1 || mutation.isPending) return
    mutation.mutate({ token, nota, comentario: comentario.trim() || undefined })
  }

  return (
    <Shell>
      <Card className="p-6">
        <h1 className="font-display text-2xl text-foreground">Como foi seu atendimento?</h1>
        <p className="mt-2 mb-4 text-sm text-muted-foreground">
          Olá, {form.clientName.split(' ')[0]}! Conte como foi o atendimento abaixo.
        </p>
        <Summary form={form} />

        <div className="mt-6">
          <StarPicker value={nota} onChange={setNota} />
        </div>

        <div className="mt-4">
          <Textarea
            label="Comentário (opcional)"
            rows={4}
            maxLength={MAX_COMMENT}
            value={comentario}
            onChange={(e) => setComentario(e.target.value)}
            hint={`${comentario.length}/${MAX_COMMENT}`}
          />
        </div>

        {submitError && (
          <p role="alert" className="mt-3 text-sm text-destructive">
            {submitError.detail ?? ERROR_COPY[submitError.kind].description}
          </p>
        )}

        <Button className="mt-6" disabled={nota < 1} loading={mutation.isPending} onClick={submit}>
          Enviar avaliação
        </Button>
      </Card>
    </Shell>
  )
}
