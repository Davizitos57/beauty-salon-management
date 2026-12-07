import { useQuery } from '@tanstack/react-query'
import { fetchBusinessHours } from '@/services/businessHoursApi'

export function useBusinessHours(enabled = true) {
  return useQuery({
    queryKey: ['business-hours'],
    queryFn: fetchBusinessHours,
    enabled,
  })
}