export type AppointmentActionType = 'CONFIRM' | 'CANCEL'

export type BackendAppointmentStatus =
  | 'SCHEDULED'
  | 'PENDING_CONFIRMATION'
  | 'CONFIRMED'
  | 'CONCLUDED'
  | 'DENIED'
  | 'RESCHEDULED'

export interface AppointmentActionPreview {
  action: AppointmentActionType
  allowed: boolean
  status: BackendAppointmentStatus
  reservationCode: string
  clientName: string
  serviceName: string
  professionalName: string
  /** LocalDate, ex.: "2026-11-27" */
  date: string
  /** LocalTime, ex.: "14:30:00" */
  startTime: string
  endTime: string
  /** Instant, ex.: "2026-11-27T02:30:00Z" */
  expiresAt: string
}

export interface AppointmentActionResult {
  action: AppointmentActionType
  status: BackendAppointmentStatus
  reservationCode: string
}

export type ActionErrorCode =
  | 'MALFORMED'
  | 'BAD_SIGNATURE'
  | 'EXPIRED'
  | 'STALE'
  | 'ACTION_NOT_ALLOWED'
  | 'NETWORK'
  | 'UNKNOWN'
