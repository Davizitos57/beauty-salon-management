export interface ScheduleSlot {
  dayOfWeek: 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY'
  /** LocalTime, ex.: "08:00:00" */
  startTime: string
  endTime: string
  blocked: boolean
}
