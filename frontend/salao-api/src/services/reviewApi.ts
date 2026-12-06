import axios from 'axios'
import api from '@/services/api'
import type {ReviewCreateRequest, ReviewForm, ReviewList, PublicReviewList} from '@/interfaces/Review'

export async function fetchReviewForm(token: string): Promise<ReviewForm> {
  const { data } = await api.get<ReviewForm>('/reviews/form', { params: { token } })
  return data
}

export async function createReview(request: ReviewCreateRequest): Promise<void> {
  await api.post('/reviews', request)
}

export async function fetchReviews(): Promise<ReviewList> {
  const { data } = await api.get<ReviewList>('/reviews')
  return data
}

export type ReviewErrorKind =
  | 'INVALID'
  | 'EXPIRED'
  | 'STALE'
  | 'ALREADY_REVIEWED'
  | 'UNAVAILABLE'
  | 'NETWORK'
  | 'UNKNOWN'

export function getReviewError(error: unknown): { kind: ReviewErrorKind; detail?: string } {
  if (!axios.isAxiosError(error)) return { kind: 'UNKNOWN' }
  if (!error.response) return { kind: 'NETWORK' }

  const { status, data } = error.response
  const body =
    typeof data === 'object' && data !== null ? (data as { code?: unknown; detail?: unknown }) : {}
  const detail = typeof body.detail === 'string' ? body.detail : undefined

  if (status === 409) {
    return { kind: detail && /ainda não/i.test(detail) ? 'UNAVAILABLE' : 'ALREADY_REVIEWED', detail }
  }
  if (status === 410) return { kind: body.code === 'STALE' ? 'STALE' : 'EXPIRED', detail }
  if (status === 400 && (body.code === 'MALFORMED' || body.code === 'BAD_SIGNATURE')) {
    return { kind: 'INVALID', detail }
  }
  return { kind: 'UNKNOWN', detail }
}

export async function fetchPublicReviews(): Promise<PublicReviewList> {
  const { data } = await api.get<PublicReviewList>('/reviews/public')
  return data
}
