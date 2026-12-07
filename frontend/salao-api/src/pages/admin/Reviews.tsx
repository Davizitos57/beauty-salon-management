import { useState } from 'react'
import { Stars, Avatar, Button, Spinner } from '../../components/ui'
import { useReviews } from '@/hooks/useReviews'

const formatDate = (dateStr: string) => {
  const [y, m, d] = dateStr.split('-').map(Number)
  return new Date(y, m - 1, d).toLocaleDateString('pt-BR', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  })
}

export default function Reviews({ title = 'Avaliações' }: { title?: string }) {
  const [filter, setFilter] = useState<number | null>(null)
  const { data, isPending, isError, refetch } = useReviews()

  const header = (
    <div className="mb-6">
      <h1
        className="text-2xl font-semibold text-foreground"
        style={{ fontFamily: 'var(--font-display)' }}
      >
        {title}
      </h1>
    </div>
  )

  if (isPending) {
    return (
      <div className="p-4 md:p-6 max-w-4xl mx-auto">
        {header}
        <div className="flex items-center justify-center gap-3 py-12 text-muted-foreground">
          <Spinner />
          <span>Carregando avaliações…</span>
        </div>
      </div>
    )
  }

  if (isError) {
    return (
      <div className="p-4 md:p-6 max-w-4xl mx-auto">
        {header}
        <div className="text-center py-12">
          <p className="text-sm text-muted-foreground mb-4">Não foi possível carregar as avaliações.</p>
          <Button variant="outline" onClick={() => void refetch()}>
            Tentar novamente
          </Button>
        </div>
      </div>
    )
  }

  if (data.total === 0) {
    return (
      <div className="p-4 md:p-6 max-w-4xl mx-auto">
        {header}
        <div className="text-center py-12 text-muted-foreground">Nenhuma avaliação ainda</div>
      </div>
    )
  }

  const filtered = filter ? data.reviews.filter((r) => r.nota === filter) : data.reviews
  const average = data.average ?? 0

  const ratingCounts = [5, 4, 3, 2, 1].map((n) => {
    const count = data.distribution[String(n)] ?? 0
    return { rating: n, count, pct: (count / data.total) * 100 }
  })

  return (
    <div className="p-4 md:p-6 max-w-4xl mx-auto">
      {header}

      <div className="bg-card border border-border rounded-xl p-6 mb-6 flex flex-col sm:flex-row gap-8 items-center">
        <div className="text-center shrink-0">
          <div
            className="text-5xl font-bold text-foreground mb-1"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            {average.toFixed(1)}
          </div>
          <Stars rating={Math.round(average)} />
          <div className="text-xs text-muted-foreground mt-2">{data.total} avaliações</div>
        </div>

        <div className="flex-1 w-full space-y-2">
          {ratingCounts.map(({ rating, count, pct }) => (
            <button
              key={rating}
              onClick={() => setFilter(filter === rating ? null : rating)}
              className="w-full flex items-center gap-3 group"
            >
              <span className="text-xs text-muted-foreground w-10 text-right shrink-0">
                {rating}★
              </span>
              <div className="flex-1 h-2 bg-muted rounded-full overflow-hidden">
                <div
                  className={`h-full rounded-full transition-all ${
                    filter === rating ? 'bg-warning' : 'bg-warning/50 group-hover:bg-warning/70'
                  }`}
                  style={{ width: `${pct}%` }}
                />
              </div>
              <span className="text-xs text-muted-foreground w-4 shrink-0">{count}</span>
            </button>
          ))}
        </div>
      </div>

      {filter && (
        <div className="mb-4 flex items-center gap-2">
          <span className="text-sm text-muted-foreground">
            Filtrando por {filter} estrela{filter > 1 ? 's' : ''}
          </span>
          <button onClick={() => setFilter(null)} className="text-xs text-primary hover:underline">
            Limpar filtro
          </button>
        </div>
      )}

      {filtered.length === 0 ? (
        <div className="text-center py-12 text-muted-foreground">
          Nenhuma avaliação com esse filtro.
        </div>
      ) : (
        <div className="grid sm:grid-cols-2 gap-4">
          {filtered.map((review) => (
            <div
              key={review.id}
              className="bg-card border border-border rounded-xl p-5 hover:shadow-sm transition-shadow"
            >
              <div className="flex items-start gap-3 mb-3">
                <Avatar name={review.clientName} size="sm" />
                <div className="flex-1 min-w-0">
                  <div className="font-medium text-sm text-foreground">{review.clientName}</div>
                  <div className="text-xs text-muted-foreground">
                    {review.serviceName} · {review.professionalName} · {formatDate(review.dataPostagem)}
                  </div>
                  <div className="text-xs text-muted-foreground">Reserva {review.reservationCode}</div>
                </div>
                <Stars rating={review.nota} />
              </div>
              {review.comentario && (
                <p className="text-sm text-foreground leading-relaxed">
                  &ldquo;{review.comentario}&rdquo;
                </p>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
