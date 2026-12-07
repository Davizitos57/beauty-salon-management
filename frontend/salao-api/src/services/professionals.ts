import api from '@/services/api'
import { getCsrfToken } from '@/services/auth'
import type { Colleague, Professional, ProfessionalPayload, Profile } from '@/interfaces/Professional'
import type { ScheduleSlot } from '@/interfaces/ScheduleSlot'

async function withCsrf() {
  const csrf = await getCsrfToken()
  return { headers: { [csrf.headerName]: csrf.token } }
}

export const fetchProfessionals = async () => (await api.get<Professional[]>('/professionals')).data

/** A mesma rota, com a resposta reduzida para quem não é admin */
export const fetchColleagues = async () => (await api.get<Colleague[]>('/professionals')).data

export const fetchProfile = async () => (await api.get<Profile>('/me')).data

export async function saveProfessional(payload: ProfessionalPayload, id?: string) {
  const config = await withCsrf()
  await (id ? api.put(`/professionals/${id}`, payload, config) : api.post('/professionals', payload, config))
}

export async function setProfessionalActive(id: string, active: boolean) {
  await api.patch(`/professionals/${id}/status`, { active }, await withCsrf())
}

export async function resetProfessionalPassword(id: string) {
  await api.post(`/professionals/${id}/reset-password`, undefined, await withCsrf())
}

export async function saveProfile(profile: Profile) {
  const { data } = await api.put<{ reloginRequired: boolean }>('/me', profile, await withCsrf())
  return data
}

export async function changeOwnPassword(currentPassword: string, newPassword: string) {
  await api.put('/me/password', { currentPassword, newPassword }, await withCsrf())
}

export async function saveSchedule(url: string, slots: ScheduleSlot[]) {
  await api.put(url, { slots }, await withCsrf())
}
