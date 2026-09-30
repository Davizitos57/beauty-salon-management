import { useState } from 'react'
import { Button } from '../../components/ui'
import { Service } from '@/interfaces/Service'
import { categories, translatedCategories } from '@/interfaces/Category'

interface ServicesProps {
  services: Service[]
  onSelect: (service: Service) => void
}

export default function Services({ services, onSelect }: ServicesProps) {
  const [activeCategory, setActiveCategory] = useState<string>("ALL");

  const filtered = activeCategory === 'ALL' ? services : services.filter((s) => s.category === activeCategory)

  return (
    <div className="max-w-6xl mx-auto px-4 py-10">
      <div className="mb-8">
        <div className="text-xs font-medium text-primary uppercase tracking-widest mb-2">Catálogo</div>
        <h1
          className="text-3xl font-semibold text-foreground mb-2"
          style={{ fontFamily: 'var(--font-display)' }}
        >
          Nossos Serviços
        </h1>
        <p className="text-muted-foreground mb-6">
          Escolha o serviço ideal e agende sem complicação.
        </p>

        <div className="flex gap-2 flex-wrap">
          {categories.map((cat) => (
            <button
              key={cat}
              onClick={() => setActiveCategory(cat)}
              className={`px-4 py-2 rounded-full text-sm font-medium transition-colors ${
                activeCategory === cat
                  ? 'bg-primary text-primary-foreground'
                  : 'bg-muted text-muted-foreground hover:bg-secondary hover:text-foreground'
              }`}
            >
              {translatedCategories[cat]}
            </button>
          ))}
        </div>
      </div>

      {filtered.length === 0 ? (
        <div className="text-center py-20 text-muted-foreground">Nenhum serviço encontrado.</div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
          {filtered.map((service) => (
            <ServiceCard key={service.id} service={service} onSelect={onSelect} />
          ))}
        </div>
      )}
    </div>
  )
}

function ServiceCard({
  service,
  onSelect,
}: {
  service: Service
  onSelect: (s: Service) => void
}) {
  const durationLabel =
    service.duration >= 60
      ? `${Math.floor(service.duration / 60)}h${service.duration % 60 ? ` ${service.duration % 60}min` : ''}`
      : `${service.duration} min`

  return (
    <div className="bg-card border border-border rounded-xl p-6 hover:shadow-md transition-all group flex flex-col">
      <div className="flex items-start justify-between mb-3">
        <span className="text-xs font-medium text-muted-foreground bg-muted px-2.5 py-1 rounded-full">
          {service.category}
        </span>
        {service.popular && (
          <span className="text-xs font-medium text-primary bg-primary/10 px-2.5 py-1 rounded-full">
            Popular
          </span>
        )}
      </div>

      <h3
        className="text-xl font-semibold text-foreground mb-2"
        style={{ fontFamily: 'var(--font-display)' }}
      >
        {service.name}
      </h3>
      <p className="text-sm text-muted-foreground leading-relaxed flex-1 mb-5">
        {service.description}
      </p>

      <div className="flex items-center gap-1.5 text-xs text-muted-foreground mb-5">
        <svg className="size-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path
            strokeLinecap="round"
            strokeLinejoin="round"
            strokeWidth={1.5}
            d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z"
          />
        </svg>
        Duração estimada: {durationLabel}
      </div>

      <div className="flex items-center justify-between pt-4 border-t border-border">
        <div>
          <div className="text-[11px] text-muted-foreground mb-0.5">A partir de</div>
          <div className="text-xl font-semibold text-foreground">
            R$ {service.price.toFixed(2).replace('.', ',')}
          </div>
        </div>
        <Button size="sm" onClick={() => onSelect(service)}>
          Agendar
        </Button>
      </div>
    </div>
  )
}
