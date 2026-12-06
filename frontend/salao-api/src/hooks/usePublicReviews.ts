import { useQuery } from '@tanstack/react-query'
import { fetchPublicReviews } from '@/services/reviewApi'

export function usePublicReviews() {
  return useQuery({
    queryKey: ['reviews', 'public'],
    queryFn: fetchPublicReviews,
  })
}