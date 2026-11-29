import { useMutation, useQuery } from '@tanstack/react-query'
import { executeAction, fetchActionPreview } from '@/services/appointmentActionApi'

export function useActionPreview(token: string | null) {
  return useQuery({
    queryKey: ['appointment-action-preview', token],
    queryFn: () => fetchActionPreview(token!),
    enabled: !!token,
    retry: false,
    refetchOnWindowFocus: false,
  })
}

export function useExecuteAction() {
  return useMutation({ mutationFn: executeAction })
}
