export type QuestionStatus = 'PENDING' | 'ANSWERED'

export type QuestionNotificationStatus =
  | 'SENT'
  | 'ERROR'
  | 'NO_EMAIL'

export interface QuestionCreateRequest {
  name: string
  cellphoneNumber: string
  email?: string | null
  pergunta: string
}

export interface QuestionCreatedResponse {
  id: string
  status: QuestionStatus
}

export interface QuestionAnswerRequest {
  resposta: string
}

export interface QuestionAnswerResponse {
  id: string
  resposta: string
  status: QuestionStatus
  dataResposta: string
  contactPhone: string | null
  notificationStatus: QuestionNotificationStatus
}

export interface QuestionItem {
  id: string

  client: {
    name: string
    cellphoneNumber: string
  }

  contactName: string | null
  contactPhone: string | null
  contactEmail: string | null

  pergunta: string
  resposta: string | null
  status: QuestionStatus

  dataEnvio: string

  dataResposta: string | null
}