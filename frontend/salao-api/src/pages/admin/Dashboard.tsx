import type { AdminView } from '../../types'
import { StatusBadge, Avatar } from '../../components/ui'
import { useDashboard } from '@/hooks/useDashboard'
import { toFrontStatus } from '@/utils/appointmentStatus'

interface DashboardProps {
  navigate: (view: AdminView) => void
  onOpenSchedule: (date?: string) => void
  onSelectAppointment: (id: string, date?: string) => void
  /** Visão de uma profissional: com as avaliações dela */
  professional?: boolean
}

function formatDuration(minutes: number | null): string {
  if (minutes == null) return ''
  if (minutes < 60) return `${minutes}m`
  const hours = Math.floor(minutes / 60)
  const rest = minutes % 60
  return rest === 0 ? `${hours}h` : `${hours}h${String(rest).padStart(2, '0')}`
}

const formatCurrency = (value: number) =>
  value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })

function formatReferenceDate(isoDate: string): string {
  const [y, m, d] = isoDate.split('-').map(Number)
  return new Date(y, m - 1, d).toLocaleDateString('pt-BR', {
    weekday: 'long',
    year: 'numeric',
    month: 'long',
    day: 'numeric',
  })
}

export default function Dashboard({ navigate, onOpenSchedule, onSelectAppointment, professional = false }: DashboardProps) {
  const { data, isLoading, isError, refetch } = useDashboard()

  if (isError) {
    return (
      <div className="p-4 md:p-6 max-w-5xl mx-auto">
        <div className="bg-card border border-border rounded-xl p-10 text-center">
          <div className="text-foreground font-medium mb-3">
            Não foi possível carregar o dashboard
          </div>
          <button
            onClick={() => void refetch()}
            className="px-4 py-2 rounded-lg bg-primary text-primary-foreground text-sm font-medium"
          >
            Tentar novamente
          </button>
        </div>
      </div>
    )
  }

  const placeholder = isLoading || !data
  const todayAgenda = data?.todayAgenda ?? []
  const statusSummary = data?.statusSummary ?? []

  return (
    <div className="p-4 md:p-6 max-w-5xl mx-auto">
      <div className="mb-6">
        <h1
          className="text-2xl font-semibold text-foreground"
          style={{ fontFamily: 'var(--font-display)' }}
        >
          Dashboard
        </h1>
        <p className="text-muted-foreground text-sm mt-0.5 capitalize">
          {data?.referenceDate ? formatReferenceDate(data.referenceDate) : '\u00a0'}
        </p>
      </div>

      {/* Stats grid */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mb-6">
        {[
          {
            label: 'Hoje',
            value: placeholder ? '—' : data.todayCount,
            sub: 'atendimentos',
            color: 'text-info',
          },
          {
            label: 'Esta semana',
            value: placeholder ? '—' : data.weekCount,
            sub: 'atendimentos',
            color: 'text-primary',
          },
          {
            label: 'Pendentes',
            value: placeholder ? '—' : data.pendingCount,
            sub: 'aguardando confirmação',
            color: 'text-warning-foreground',
          },
          {
            label: 'Receita semanal',
            value: placeholder ? '—' : formatCurrency(data.weekRevenue),
            sub: 'confirmados + concluídos',
            color: 'text-success',
          },
        ].map(({ label, value, sub, color }) => (
          <div key={label} className="bg-card border border-border rounded-xl p-4 md:p-5">
            <div className="text-xs text-muted-foreground font-medium mb-1">{label}</div>
            <div className={`text-2xl font-bold mb-0.5 ${color}`}>{value}</div>
            <div className="text-xs text-muted-foreground">{sub}</div>
          </div>
        ))}
      </div>

      <div className="grid md:grid-cols-3 gap-6">
        {/* Today's agenda */}
        <div className="md:col-span-2">
          <div className="flex items-center justify-between mb-4">
            <h2 className="font-semibold text-foreground">Agenda de Hoje</h2>
            <button
              onClick={() => onOpenSchedule(data?.referenceDate)}
              className="text-sm text-primary hover:underline"
            >
              Ver completa →
            </button>
          </div>

          <div className="space-y-2">
            {placeholder ? (
              <div className="bg-card border border-border rounded-xl p-10 text-center text-muted-foreground text-sm">
                Carregando...
              </div>
            ) : todayAgenda.length === 0 ? (
              <div className="bg-card border border-border rounded-xl p-10 text-center">
                <div className="text-muted-foreground text-sm">
                  Nenhum atendimento agendado para hoje.
                </div>
              </div>
            ) : (
              todayAgenda.map((appt) => (
                <button
                  key={appt.id}
                  onClick={() => onSelectAppointment(appt.id, data?.referenceDate)}
                  className="w-full text-left bg-card border border-border rounded-xl p-4 hover:shadow-sm hover:border-primary/30 transition-all"
                >
                  <div className="flex items-center gap-3">
                    <div className="text-center min-w-[52px] shrink-0">
                      <div className="text-base font-bold text-foreground">{appt.startTime.slice(0, 5)}</div>
                      <div className="text-xs text-muted-foreground">
                        {formatDuration(appt.durationMinutes)}
                      </div>
                    </div>
                    <div className="w-px h-10 bg-border shrink-0" />
                    <Avatar name={appt.clientName ?? '?'} size="sm" />
                    <div className="flex-1 min-w-0">
                      <div className="font-medium text-sm text-foreground truncate">
                        {appt.clientName}
                      </div>
                      <div className="text-xs text-muted-foreground truncate">{appt.serviceName}</div>
                    </div>
                    <StatusBadge status={toFrontStatus(appt.status)} />
                  </div>
                </button>
              ))
            )}
          </div>
        </div>

        {/* Sidebar */}
        <div className="space-y-4">
          {/* Status overview */}
          <div>
            <h2 className="font-semibold text-foreground mb-3">Resumo por Status</h2>
            <div className="bg-card border border-border rounded-xl p-5 space-y-3">
              {statusSummary.map(({ status, count }) => (
                <div key={status} className="flex items-center justify-between">
                  <StatusBadge status={toFrontStatus(status)} />
                  <span className="font-semibold text-foreground">{count}</span>
                </div>
              ))}
            </div>
          </div>

          {/* Quick links */}
          <div className="space-y-2">
            <button
              onClick={() => navigate('admin-questions')}
              className="w-full text-left bg-card border border-border rounded-xl p-4 hover:border-primary/30 transition-colors group"
            >
              <div className="font-medium text-sm text-foreground group-hover:text-primary transition-colors">
                Dúvidas Pendentes
              </div>
              <div className="text-xs text-muted-foreground mt-0.5">
                {placeholder ? 'Ver mensagens das clientes' : `${data.pendingQuestions} aguardando resposta`}
              </div>
            </button>
            <button
              onClick={() => navigate('admin-reviews')}
              className="w-full text-left bg-card border border-border rounded-xl p-4 hover:border-primary/30 transition-colors group"
            >
              <div className="font-medium text-sm text-foreground group-hover:text-primary transition-colors">
                {professional ? 'Minhas avaliações' : 'Avaliações Recentes'}
              </div>
              <div className="text-xs text-muted-foreground mt-0.5">
                {placeholder
                  ? 'Ver avaliações'
                  : data.reviews.average == null
                    ? 'Nenhuma avaliação ainda'
                    : `${data.reviews.average} ★ · ${data.reviews.total} avaliações`}
              </div>
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}