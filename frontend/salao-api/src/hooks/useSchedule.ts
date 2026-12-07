import { useQuery } from '@tanstack/react-query'
import api from '@/services/api'
import type { ScheduleSlot } from '@/interfaces/ScheduleSlot'

export function useSchedule(url: string) {
  return useQuery({
    queryKey: ['schedule', url],
    queryFn: async () => (await api.get<ScheduleSlot[]>(url)).data,
  })
}
