import { useMutation, useQueryClient } from '@tanstack/react-query'
import axios from 'axios'
import api from '@/services/api'
import type { BackendAppointmentStatus } from '@/interfaces/AppointmentAction'

interface StatusChange {
  id: string
  status: BackendAppointmentStatus
}

const patchStatus = async ({ id, status }: StatusChange) => {
  const response = await api.patch(`/appointments/${id}/status`, { status })
  return response.data
}

export function useAppointmentStatusMutate() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: patchStatus,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['agenda'] })
      void queryClient.invalidateQueries({ queryKey: ['dashboard-data'] })
    },
    onError: (error) => {
      // 4xx: o estado mudou por fora (ex.: a cliente confirmou pelo e-mail); recarrega a agenda
      const status = axios.isAxiosError(error) ? error.response?.status : undefined
      if (status !== undefined && status < 500) {
        void queryClient.invalidateQueries({ queryKey: ['agenda'] })
      }
    },
  })
}
