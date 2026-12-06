import api from '@/services/api'
import { getCsrfToken } from '@/services/auth'

import type {
  QuestionCreateRequest,
  QuestionCreatedResponse,
  QuestionAnswerRequest,
  QuestionAnswerResponse,
  QuestionItem,
  QuestionStatus,
} from '@/interfaces/Question'

export async function createQuestion(request: QuestionCreateRequest,): Promise<QuestionCreatedResponse> {
  const { data } = await api.post<QuestionCreatedResponse>(
    '/questions',
    request,
  )

  return data
}

export async function fetchQuestions(): Promise<QuestionItem[]> {
  const { data } = await api.get<QuestionItem[]>('/questions')

  return data
}

export async function fetchQuestion(id: string): Promise<QuestionItem> {
  const { data } = await api.get<QuestionItem>(
    `/questions/${id}`,
  )

  return data
}

export async function fetchQuestionsByStatus(questionStatus: QuestionStatus): Promise<QuestionItem[]> {
  const { data } = await api.get<QuestionItem[]>(
    '/questions/search/status',
    {
      params: { questionStatus },
    },
  )

  return data
}

export async function answerQuestion(id: string, request: QuestionAnswerRequest): Promise<QuestionAnswerResponse> {
  const csrf = await getCsrfToken()

  const { data } = await api.patch<QuestionAnswerResponse>(
    `/questions/${id}/answer`,
    request,
    {
      headers: {
        [csrf.headerName]: csrf.token,
      },
    },
  )

  return data
}