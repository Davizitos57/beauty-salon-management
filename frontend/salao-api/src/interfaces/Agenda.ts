import type { BackendAppointmentStatus } from './AppointmentAction'

export type AgendaView = 'DAILY' | 'WEEKLY'

export interface AgendaSummary {
  /** Agendamentos não cancelados */
  total: number
  scheduled: number
  pendingConfirmation: number
  confirmed: number
  concluded: number
  rescheduled: number
  canceled: number
  expectedRevenue: number
}

export interface AgendaItem {
  id: string
  serviceId: string | null
  serviceName: string | null
  professionalId: string | null
  professionalName: string | null
  startDateTime: string
  endDateTime: string
  durationMinutes: number | null
  appliedPrice: number | null
  status: string
  observation: string | null
}

export interface AgendaClient {
  id: string | null
  name: string
  cellphoneNumber: string | null
  email: string | null
}

export interface AgendaAppointment {
  id: string
  reservationCode: string | null
  /** LocalDate do primeiro serviço, ex.: "2026-11-29" */
  date: string
  /** LocalTime, ex.: "15:30:00" */
  startTime: string
  endTime: string
  durationMinutes: number | null
  status: BackendAppointmentStatus
  totalPrice: number
  generalObservation: string | null
  client: AgendaClient | null
  /** Nomes dos serviços separados por vírgula */
  serviceNames: string
  professionalNames: string
  items: AgendaItem[]
  /** Só na visão da profissional: há serviços de colegas neste agendamento */
  shared?: boolean
}

export interface AgendaDay {
  date: string
  summary: AgendaSummary
  appointments: AgendaAppointment[]
}

export interface AgendaResponse {
  view: AgendaView
  referenceDate: string
  startDate: string
  endDate: string
  statusFilter: BackendAppointmentStatus[]
  summary: AgendaSummary
  days: AgendaDay[]
}
