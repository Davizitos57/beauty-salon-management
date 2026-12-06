import {useMutation, useQueryClient} from '@tanstack/react-query'
import { createQuestion } from '@/services/questionApi'

export function useCreateQuestion() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: createQuestion,

    retry: false,

    onSuccess: () => {
      void queryClient.invalidateQueries({
        queryKey: ['questions'],
      })
    },
  })
}