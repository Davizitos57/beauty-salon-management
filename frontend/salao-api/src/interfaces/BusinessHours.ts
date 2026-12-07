export type DayOfWeek =
  | 'MONDAY'
  | 'TUESDAY'
  | 'WEDNESDAY'
  | 'THURSDAY'
  | 'FRIDAY'
  | 'SATURDAY'
  | 'SUNDAY'

export interface BusinessHours {
  dayOfWeek: DayOfWeek
  open: boolean
  startTime: string | null
  endTime: string | null
}

export interface BusinessHoursUpdateRequest {
  days: BusinessHours[]
}
