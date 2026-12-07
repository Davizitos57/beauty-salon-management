import type { UserRole } from '@/services/auth'
import type { AdminView } from '@/types'

const VIEWS_BY_ROLE: Record<UserRole, AdminView[]> = {
  ADMIN: [
    'admin-dashboard',
    'admin-schedule',
    'admin-manage-services',
    'admin-questions',
    'admin-reviews',
    'admin-professionals',
  ],
  PROFESSIONAL: [
    'admin-dashboard',
    'admin-schedule',
    'admin-questions',
    'admin-reviews',
    'admin-professionals', // somente consulta
    'admin-my-data',
    'admin-my-schedule',
  ],
}

/** hasProfile: quem está logada também é profissional do salão (caso da admin Elisete) */
export function allowedViews(role: UserRole, hasProfile = false): AdminView[] {
  const views = VIEWS_BY_ROLE[role]
  return role === 'ADMIN' && hasProfile ? [...views, 'admin-my-schedule', 'admin-my-data'] : views
}

/** Só esconde telas; quem protege os dados é o backend. */
export function resolveView(view: AdminView, role: UserRole, hasProfile = false): AdminView {
  return allowedViews(role, hasProfile).includes(view) ? view : 'admin-dashboard'
}
