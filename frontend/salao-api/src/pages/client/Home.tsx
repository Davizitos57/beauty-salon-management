import type { ClientView } from '../../types'
import { Button, Stars } from '../../components/ui'
import { Service } from '@/interfaces/Service'
import { usePublicReviews } from '@/hooks/usePublicReviews'

interface HomeProps {
  navigate: (view: ClientView) => void
  onServiceSelect: (service: Service) => void
  popularServices: Service[] | undefined
}

export default function Home({ navigate, onServiceSelect, popularServices }: HomeProps) {
  const {data: publicReviews, isLoading: reviewsLoading, isError: reviewsError} = usePublicReviews()
  const featuredReviews = publicReviews?.reviews ?? []

  return (
    <div>
      {/* Hero */}
      <section className="relative overflow-hidden bg-secondary">
        <div className="max-w-6xl mx-auto px-4 py-20 md:py-28 grid md:grid-cols-2 gap-12 items-center">
          <div>
            <div className="inline-flex items-center gap-2 bg-primary/10 text-primary px-3 py-1 rounded-full text-xs font-medium mb-6">
              <span className="size-1.5 bg-primary rounded-full" />
              Agendamento online disponível
            </div>
            <h1
              className="text-4xl md:text-5xl lg:text-6xl font-semibold text-foreground leading-tight mb-6"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              Realce sua beleza com cuidado e{' '}
              <em className="text-primary not-italic">elegância</em>
            </h1>
            <p className="text-muted-foreground text-lg leading-relaxed mb-8 max-w-md">
              Agende seu horário em poucos minutos, sem cadastro. Nossos profissionais estão prontos
              para te receber.
            </p>
            <div className="flex flex-wrap gap-3">
              <Button size="lg" onClick={() => navigate('booking')}>
                Agendar Agora
              </Button>
              <Button size="lg" variant="outline" onClick={() => navigate('services')}>
                Ver Serviços
              </Button>
            </div>
          </div>

          <div className="hidden md:block relative">
            <div className="aspect-[4/5] rounded-2xl overflow-hidden bg-muted">
              <img
                src="https://images.unsplash.com/photo-1560066984-138dadb4c035?w=600&h=750&fit=crop&auto=format"
                alt="Interior elegante de salão de beleza"
                className="size-full object-cover"
              />
            </div>
            {/* Floating confirmation card */}
            <div className="absolute -bottom-4 -left-6 bg-card rounded-xl p-4 shadow-lg border border-border">
              <div className="flex items-center gap-3">
                <div className="size-10 bg-success/10 rounded-full flex items-center justify-center shrink-0">
                  <svg className="size-5 text-success" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth={2}
                      d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"
                    />
                  </svg>
                </div>
                <div>
                  <div className="text-sm font-semibold text-foreground">Agendamento Confirmado</div>
                  <div className="text-xs text-muted-foreground">Hoje às 14:00 · Corte Feminino</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Feature pills */}
      <section className="max-w-6xl mx-auto px-4 py-16">
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
          {[
            {
              icon: (
                <svg className="size-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={1.5}
                    d="M15.75 5.25a3 3 0 013 3m3 0a6 6 0 01-7.029 5.912c-.563-.097-1.159.026-1.563.43L10.5 17.25H8.25v2.25H6v2.25H2.25v-2.818c0-.597.237-1.17.659-1.591l6.499-6.499c.404-.404.527-1 .43-1.563A6 6 0 1121.75 8.25z"
                  />
                </svg>
              ),
              title: 'Sem Cadastro',
              description:
                'Agende seu horário sem precisar criar uma conta ou fazer login. Simples assim.',
            },
            {
              icon: (
                <svg className="size-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={1.5}
                    d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z"
                  />
                </svg>
              ),
              title: 'Rápido e Simples',
              description:
                'Escolha o serviço, data e horário em menos de 2 minutos. Totalmente online.',
            },
            {
              icon: (
                <svg className="size-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={1.5}
                    d="M9 12.75L11.25 15 15 9.75M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
                  />
                </svg>
              ),
              title: 'Confirmação Imediata',
              description:
                'Receba a confirmação do agendamento na hora, sem precisar esperar retorno.',
            },
          ].map(({ icon, title, description }) => (
            <div
              key={title}
              className="flex gap-4 p-6 bg-card border border-border rounded-xl hover:shadow-sm transition-shadow"
            >
              <div className="size-10 bg-primary/10 text-primary rounded-lg flex items-center justify-center shrink-0">
                {icon}
              </div>
              <div>
                <div className="font-semibold text-foreground mb-1">{title}</div>
                <div className="text-sm text-muted-foreground">{description}</div>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Popular services */}
      <section className="bg-secondary py-16">
        <div className="max-w-6xl mx-auto px-4">
          <div className="flex items-end justify-between mb-8">
            <div>
              <div className="text-xs font-medium text-primary uppercase tracking-widest mb-2">
                Serviços em Destaque
              </div>
              <h2
                className="text-3xl font-semibold text-foreground"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                O que oferecemos
              </h2>
            </div>
            <button
              onClick={() => navigate('services')}
              className="text-sm text-primary font-medium hover:underline hidden sm:block"
            >
              Ver todos →
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
            {(popularServices ?? []).map((service) => (
              <div
                key={service.id}
                className="bg-card border border-border rounded-xl p-6 hover:shadow-md transition-shadow group"
              >
                <div className="flex items-start justify-between mb-4">
                  <span className="text-xs font-medium text-muted-foreground bg-muted px-2.5 py-1 rounded-full">
                    {service.category}
                  </span>
                  <span className="text-xs text-muted-foreground flex items-center gap-1">
                    <svg className="size-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        strokeWidth={2}
                        d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z"
                      />
                    </svg>
                    {service.duration >= 60
                      ? `${Math.floor(service.duration / 60)}h${service.duration % 60 ? `${service.duration % 60}m` : ''}`
                      : `${service.duration}min`}
                  </span>
                </div>
                <h3
                  className="text-xl font-semibold text-foreground mb-2"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  {service.name}
                </h3>
                <p className="text-sm text-muted-foreground mb-5 line-clamp-2">{service.description}</p>
                <div className="flex items-center justify-between">
                  <div className="font-semibold text-foreground">
                    R$ {service.price.toFixed(2).replace('.', ',')}
                  </div>
                  <button
                    onClick={() => onServiceSelect(service)}
                    className="text-sm font-medium text-primary hover:underline"
                  >
                    Agendar →
                  </button>
                </div>
              </div>
            ))}
          </div>

          <div className="mt-6 sm:hidden text-center">
            <Button variant="outline" onClick={() => navigate('services')}>
              Ver todos os serviços
            </Button>
          </div>
        </div>
      </section>

      {/* How it works */}
      <section className="max-w-6xl mx-auto px-4 py-16">
        <div className="text-center mb-12">
          <div className="text-xs font-medium text-primary uppercase tracking-widest mb-2">
            Como funciona
          </div>
          <h2
            className="text-3xl font-semibold text-foreground"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            Agende em 3 passos simples
          </h2>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-10">
          {[
            {
              step: 1,
              title: 'Escolha o serviço',
              description: 'Navegue pelo catálogo e selecione o serviço desejado.',
            },
            {
              step: 2,
              title: 'Escolha data e hora',
              description: 'Veja os horários disponíveis e escolha o que melhor se encaixa na sua rotina.',
            },
            {
              step: 3,
              title: 'Confirme o agendamento',
              description: 'Informe seu nome e contato. Pronto! Tudo certo sem complicação.',
            },
          ].map(({ step, title, description }) => (
            <div key={step} className="flex flex-col items-center text-center">
              <div className="size-12 bg-primary text-primary-foreground rounded-full flex items-center justify-center text-xl font-semibold mb-4" style={{ fontFamily: 'var(--font-display)' }}>
                {step}
              </div>
              <h3 className="font-semibold text-foreground mb-2">{title}</h3>
              <p className="text-sm text-muted-foreground">{description}</p>
            </div>
          ))}
        </div>
        <div className="text-center mt-10">
          <Button size="lg" onClick={() => navigate('booking')}>
            Começar Agendamento
          </Button>
        </div>
      </section>

      {/* Reviews */}
      <section className="bg-secondary py-16">
        <div className="max-w-6xl mx-auto px-4">
          <div className="text-center mb-10">
            <div className="text-xs font-medium text-primary uppercase tracking-widest mb-2">
              Avaliações
            </div>

            <h2
              className="text-3xl font-semibold text-foreground"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              O que nossas clientes dizem
            </h2>

            {publicReviews &&
              publicReviews.total > 0 &&
              publicReviews.average !== null && (
                <div className="flex items-center justify-center gap-2 mt-3">
                  <Stars rating={Math.round(publicReviews.average)} />

                  <span className="text-sm text-muted-foreground">
                    {publicReviews.average.toFixed(1).replace('.', ',')} de 5
                    {' · '}
                    {publicReviews.total}{' '}
                    {publicReviews.total === 1 ? 'avaliação' : 'avaliações'}
                  </span>
                </div>
              )}

            {publicReviews?.includesDemo && (
              <p className="text-xs text-muted-foreground mt-2">
                Inclui avaliações fictícias para demonstração.
              </p>
            )}
          </div>

          {reviewsLoading && (
            <p className="text-center text-sm text-muted-foreground">
              Carregando avaliações...
            </p>
          )}

          {reviewsError && (
            <p
              role="alert"
              className="text-center text-sm text-muted-foreground"
            >
              Não foi possível carregar as avaliações no momento.
            </p>
          )}

          {!reviewsLoading && !reviewsError && (
            <>
              {featuredReviews.length === 0 ? (
                <p className="text-center text-sm text-muted-foreground">
                  {publicReviews?.total ? 'Ainda não há comentários disponíveis.' : 'Ainda não temos avaliações.'}
                </p>
              ) : (
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
                  {featuredReviews.map((review) => (
                    <div
                      key={review.id}
                      className="bg-card border border-border rounded-xl p-6"
                    >
                      <Stars rating={review.nota} />

                      <p className="text-sm text-foreground mt-3 mb-5 leading-relaxed">
                        &ldquo;{review.comentario}&rdquo;
                      </p>

                      <div className="flex items-center gap-2.5">
                        <div className="size-8 bg-primary/10 text-primary rounded-full flex items-center justify-center text-xs font-semibold shrink-0">
                          {(review.clientName?.trim() || 'Cliente do salão')
                            .split(/\s+/)
                            .slice(0, 2)
                            .map((name) => name[0])
                            .join('')}
                        </div>

                        <div>
                          <div className="text-xs font-semibold text-foreground">
                            {review.clientName?.trim() || 'Cliente do salão'}
                          </div>

                          <div className="text-xs text-muted-foreground">
                            {review.serviceName}
                          </div>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </>
          )}
        </div>
      </section>

      {/* CTA */}
      <section className="max-w-6xl mx-auto px-4 py-16">
        <div className="bg-primary rounded-2xl p-10 md:p-16 text-center">
          <h2
            className="text-3xl md:text-4xl font-semibold text-primary-foreground mb-4"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            Pronta para se cuidar?
          </h2>
          <p className="text-primary-foreground/80 text-lg mb-8">
            Agende agora mesmo e venha se sentir linda!
          </p>
          <div className="flex flex-wrap gap-3 justify-center">
            <button
              onClick={() => navigate('booking')}
              className="h-12 px-7 rounded-lg bg-primary-foreground text-primary text-base font-medium hover:opacity-90 transition-opacity"
            >
              Agendar Agora
            </button>
            <button
              onClick={() => navigate('questions')}
              className="h-12 px-7 rounded-lg border border-primary-foreground/30 text-primary-foreground text-base font-medium hover:bg-primary-foreground/10 transition-colors"
            >
              Enviar uma Dúvida
            </button>
          </div>
        </div>
      </section>
    </div>
  )
}