import axios from 'axios'
import api from '@/services/api'
import type {
  ActionErrorCode,
  AppointmentActionPreview,
  AppointmentActionResult,
} from '@/interfaces/AppointmentAction'

const SERVER_ERROR_CODES: readonly ActionErrorCode[] = [
  'MALFORMED',
  'BAD_SIGNATURE',
  'EXPIRED',
  'STALE',
  'ACTION_NOT_ALLOWED',
]

export async function fetchActionPreview(token: string): Promise<AppointmentActionPreview> {
  const { data } = await api.get<AppointmentActionPreview>('/appointments/actions/preview', {
    params: { token },
  })
  return data
}

export async function executeAction(token: string): Promise<AppointmentActionResult> {
  const { data } = await api.post<AppointmentActionResult>('/appointments/actions', { token })
  return data
}

export function getActionError(error: unknown): { code: ActionErrorCode; detail?: string } {
  if (!axios.isAxiosError(error)) return { code: 'UNKNOWN' }
  if (!error.response) return { code: 'NETWORK' }

  const data: unknown = error.response.data
  const body =
    typeof data === 'object' && data !== null ? (data as { code?: unknown; detail?: unknown }) : {}
  const detail = typeof body.detail === 'string' ? body.detail : undefined
  const code = SERVER_ERROR_CODES.find((c) => c === body.code)

  return code ? { code, detail } : { code: 'UNKNOWN', detail }
}
