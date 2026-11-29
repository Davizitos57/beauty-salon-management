import { keepPreviousData, useQuery } from '@tanstack/react-query'
import api from '@/services/api'
import type { AgendaResponse, AgendaView } from '@/interfaces/Agenda'
import type { BackendAppointmentStatus } from '@/interfaces/AppointmentAction'

interface UseAgendaParams {
  view: AgendaView
  /** Dia de referência, ISO (ex.: "2026-11-29") */
  date: string
  /** Vazio = sem filtro (todos, menos cancelados) */
  statuses?: BackendAppointmentStatus[]
}

export const fetchAgenda = async ({
  view,
  date,
  statuses = [],
}: UseAgendaParams): Promise<AgendaResponse> => {
  const response = await api.get<AgendaResponse>('/appointments/agenda', {
    params: { view, date, status: statuses.length > 0 ? statuses : undefined },
    // status=A&status=B, sem colchetes
    paramsSerializer: { indexes: null },
  })
  return response.data
}

export function useAgenda(params: UseAgendaParams) {
  const { view, date, statuses = [] } = params
  return useQuery({
    queryKey: ['agenda', view, date, statuses],
    queryFn: () => fetchAgenda({ view, date, statuses }),
    placeholderData: keepPreviousData,
  })
}
