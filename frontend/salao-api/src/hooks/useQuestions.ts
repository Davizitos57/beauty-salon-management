import { useQuery } from '@tanstack/react-query'
import { fetchQuestions } from '@/services/questionApi'

export function useQuestions(enabled = true) {
  return useQuery({
    queryKey: ['questions'],
    queryFn: fetchQuestions,
    enabled,
    retry: false,
  })
}