import type {
  ActionErrorCode,
  AppointmentActionType,
  BackendAppointmentStatus,
} from '@/interfaces/AppointmentAction'

export interface ActionCopy {
  pageTitle: string
  modalTitle: string
  modalDescription: string
  confirmLabel: string
  successTitle: string
  successDescription: string
  tone: 'primary' | 'danger'
}

export function formatDate(isoDate: string): string {
  const [y, m, d] = isoDate.split('-').map(Number)
  const weekday = new Intl.DateTimeFormat('pt-BR', { weekday: 'long' }).format(
    new Date(y, m - 1, d),
  )
  const dd = String(d).padStart(2, '0')
  const mm = String(m).padStart(2, '0')
  return `${weekday}, ${dd}/${mm}/${y}`
}

export function formatTime(time: string): string {
  return time.slice(0, 5)
}

export function formatDateTime(instant: string): string {
  const parts = new Intl.DateTimeFormat('pt-BR', {
    timeZone: 'America/Sao_Paulo',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(new Date(instant))
  const get = (type: string) => parts.find((p) => p.type === type)?.value ?? ''
  return `${get('day')}/${get('month')}/${get('year')} às ${get('hour')}:${get('minute')}`
}

const STATUS_LABELS: Record<BackendAppointmentStatus, string> = {
  SCHEDULED: 'Agendado',
  PENDING_CONFIRMATION: 'Aguardando confirmação',
  CONFIRMED: 'Confirmado',
  CONCLUDED: 'Concluído',
  DENIED: 'Cancelado',
  RESCHEDULED: 'Reagendado',
}

export function statusLabel(status: BackendAppointmentStatus): string {
  return STATUS_LABELS[status]
}

const ACTION_COPY: Record<AppointmentActionType, ActionCopy> = {
  CONFIRM: {
    pageTitle: 'Confirmar presença',
    modalTitle: 'Confirmar presença?',
    modalDescription: 'Vamos avisar o salão que você comparecerá no horário abaixo.',
    confirmLabel: 'Sim, confirmar presença',
    successTitle: 'Presença confirmada!',
    successDescription: 'Obrigado! Te esperamos no horário marcado.',
    tone: 'primary',
  },
  CANCEL: {
    pageTitle: 'Cancelar agendamento',
    modalTitle: 'Cancelar este agendamento?',
    modalDescription:
      'O horário será liberado para outros clientes. Esta ação não pode ser desfeita por este link.',
    confirmLabel: 'Sim, cancelar agendamento',
    successTitle: 'Agendamento cancelado',
    successDescription: 'Seu horário foi liberado. Quando quiser, faça um novo agendamento.',
    tone: 'danger',
  },
}

export function actionCopy(action: AppointmentActionType): ActionCopy {
  return ACTION_COPY[action]
}

const ERROR_TITLES: Record<ActionErrorCode, string> = {
  MALFORMED: 'Link inválido',
  BAD_SIGNATURE: 'Link inválido',
  EXPIRED: 'Link expirado',
  STALE: 'Link desatualizado',
  ACTION_NOT_ALLOWED: 'Ação não permitida',
  NETWORK: 'Não foi possível conectar',
  UNKNOWN: 'Algo deu errado',
}

export function errorMessage(
  code: ActionErrorCode,
  backendDetail?: string,
): { title: string; description: string } {
  const fallback =
    code === 'NETWORK'
      ? 'Verifique sua conexão e tente novamente.'
      : 'Entre em contato com o salão informando o código da reserva.'
  // Link antigo: o horário mudou. O e-mail de alteração mais recente traz os botões que valem.
  const description =
    code === 'STALE' && backendDetail
      ? `${backendDetail} Se você recebeu um e-mail de alteração de horário, use os botões dele.`
      : backendDetail || fallback
  return { title: ERROR_TITLES[code], description }
}
