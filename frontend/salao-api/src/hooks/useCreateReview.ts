import { useMutation, useQueryClient } from '@tanstack/react-query'
import { createReview } from '@/services/reviewApi'

export function useCreateReview() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: createReview,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['reviews'] })
      void queryClient.invalidateQueries({ queryKey: ['dashboard-data'] })
    },
  })
}
