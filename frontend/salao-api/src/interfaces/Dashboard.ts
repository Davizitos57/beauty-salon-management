import type { BackendAppointmentStatus } from './AppointmentAction'

export interface DashboardStatusCount {
  status: BackendAppointmentStatus
  count: number
}

export interface DashboardAgendaService {
  id: string
  serviceName: string | null
  professionalName: string | null
  startDateTime: string
  endDateTime: string
  durationMinutes: number | null
  status: string
}

export interface DashboardAgendaItem {
  id: string
  reservationCode: string | null
  /** LocalTime, ex.: "15:30:00" */
  startTime: string
  endTime: string
  durationMinutes: number | null
  clientName: string | null
  /** Nomes dos serviços separados por vírgula */
  serviceName: string
  professionalName: string
  status: BackendAppointmentStatus
  items?: DashboardAgendaService[]
}

export interface DashboardData {
  referenceDate: string
  weekStart: string
  weekEnd: string
  todayCount: number
  weekCount: number
  pendingCount: number
  weekRevenue: number
  statusSummary: DashboardStatusCount[]
  todayAgenda: DashboardAgendaItem[]
  pendingQuestions: number
  reviews: { average: number | null; total: number }
}
