import { useState } from 'react'
import { REVIEWS } from '../../data'
import { Stars, Avatar } from '../../components/ui'

export default function Reviews() {
  const [filter, setFilter] = useState<number | null>(null)

  const filtered = filter ? REVIEWS.filter((r) => r.rating === filter) : REVIEWS
  const avgRating = REVIEWS.reduce((sum, r) => sum + r.rating, 0) / REVIEWS.length

  const ratingCounts = [5, 4, 3, 2, 1].map((n) => ({
    rating: n,
    count: REVIEWS.filter((r) => r.rating === n).length,
    pct: (REVIEWS.filter((r) => r.rating === n).length / REVIEWS.length) * 100,
  }))

  const formatDate = (dateStr: string) => {
    const [y, m, d] = dateStr.split('-').map(Number)
    return new Date(y, m - 1, d).toLocaleDateString('pt-BR', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    })
  }

  return (
    <div className="p-4 md:p-6 max-w-4xl mx-auto">
      <div className="mb-6">
        <h1
          className="text-2xl font-semibold text-foreground"
          style={{ fontFamily: 'var(--font-display)' }}
        >
          Avaliações
        </h1>
      </div>

      {/* Stats card */}
      <div className="bg-card border border-border rounded-xl p-6 mb-6 flex flex-col sm:flex-row gap-8 items-center">
        <div className="text-center shrink-0">
          <div
            className="text-5xl font-bold text-foreground mb-1"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            {avgRating.toFixed(1)}
          </div>
          <Stars rating={Math.round(avgRating)} />
          <div className="text-xs text-muted-foreground mt-2">
            {REVIEWS.length} avaliações
          </div>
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

      {/* Filter indicator */}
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
                    {review.service} · {formatDate(review.date)}
                  </div>
                </div>
                <Stars rating={review.rating} />
              </div>
              <p className="text-sm text-foreground leading-relaxed">
                &ldquo;{review.comment}&rdquo;
              </p>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
