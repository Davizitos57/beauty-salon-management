export interface ReviewFormItem {
  serviceName: string
  professionalName: string
  startDateTime: string
  endDateTime: string
}

export interface ReviewForm {
  allowed: boolean
  alreadyReviewed: boolean
  reservationCode: string
  clientName: string
  serviceName: string
  professionalName: string
  /** LocalDate, ex.: "2026-11-29" */
  date: string
  /** LocalTime, ex.: "14:30:00" */
  startTime: string
  items: ReviewFormItem[]
}

export interface ReviewCreateRequest {
  token: string
  nota: number
  comentario?: string
}

export interface ReviewItem {
  id: string
  clientName: string
  serviceName: string
  professionalName: string
  reservationCode: string
  nota: number
  comentario: string | null
  /** LocalDate, ex.: "2026-11-29" */
  dataPostagem: string
}

export interface ReviewList {
  average: number | null
  total: number
  /** Quantidade por nota; chaves "1" a "5" */
  distribution: Record<string, number>
  reviews: ReviewItem[]
}

export interface PublicReviewItem {
  id: string
  clientName: string
  serviceName: string
  nota: number
  comentario: string
  dataPostagem: string
  demo: boolean
}

export interface PublicReviewList {
  average: number | null
  total: number
  includesDemo: boolean
  reviews: PublicReviewItem[]
}