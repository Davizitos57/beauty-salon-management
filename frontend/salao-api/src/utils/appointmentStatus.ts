import type { BackendAppointmentStatus } from '@/interfaces/AppointmentAction'
import type { AppointmentStatus } from '@/types'

const FRONT_STATUS: Record<BackendAppointmentStatus, AppointmentStatus> = {
  SCHEDULED: 'agendado',
  PENDING_CONFIRMATION: 'pendente_confirmacao',
  CONFIRMED: 'confirmado',
  CONCLUDED: 'concluido',
  DENIED: 'cancelado',
  RESCHEDULED: 'reagendado',
}

export function toFrontStatus(status: BackendAppointmentStatus): AppointmentStatus {
  return FRONT_STATUS[status]
}
