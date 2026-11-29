import { useQuery } from '@tanstack/react-query'
import { fetchReviewForm } from '@/services/reviewApi'

export function useReviewForm(token: string | null) {
  return useQuery({
    queryKey: ['review-form', token],
    queryFn: () => fetchReviewForm(token!),
    enabled: !!token,
    retry: false,
    refetchOnWindowFocus: false,
  })
}
