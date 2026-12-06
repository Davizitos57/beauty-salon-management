import {useMutation, useQueryClient} from '@tanstack/react-query'
import { answerQuestion } from '@/services/questionApi'
import type {QuestionAnswerRequest, QuestionItem} from '@/interfaces/Question'

interface AnswerQuestionParams {
  id: string
  request: QuestionAnswerRequest
}

export function useAnswerQuestion() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ id, request }: AnswerQuestionParams) =>
      answerQuestion(id, request),

    retry: false,

    onSuccess: (response) => {
      queryClient.setQueryData<QuestionItem[]>(
        ['questions'],
        (questions) =>
          questions?.map((question) =>
            question.id === response.id
              ? {
                  ...question,
                  resposta: response.resposta,
                  status: response.status,
                  dataResposta: response.dataResposta,
                }
              : question,
          ),
      )

      void queryClient.invalidateQueries({
        queryKey: ['questions'],
      })

      void queryClient.invalidateQueries({
        queryKey: ['dashboard-data'],
      })
    },

    onError: () => {
      void queryClient.invalidateQueries({
        queryKey: ['questions'],
      })
    },
  })
}