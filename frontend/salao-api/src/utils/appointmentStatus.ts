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

const BACKEND_STATUS = Object.fromEntries(
  Object.entries(FRONT_STATUS).map(([backend, front]) => [front, backend]),
) as Record<AppointmentStatus, BackendAppointmentStatus>

export function toFrontStatus(status: BackendAppointmentStatus): AppointmentStatus {
  return FRONT_STATUS[status]
}

export function toBackendStatus(status: AppointmentStatus): BackendAppointmentStatus {
  return BACKEND_STATUS[status]
}
