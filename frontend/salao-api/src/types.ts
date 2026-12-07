export type AppointmentStatus =
  | 'agendado'
  | 'pendente_confirmacao'
  | 'confirmado'
  | 'concluido'
  | 'cancelado'
  | 'reagendado'

export type ClientView = 'home' | 'services' | 'booking' | 'questions'

export type AdminView =
  | 'admin-login'
  | 'admin-dashboard'
  | 'admin-schedule'
  | 'admin-manage-services'
  | 'admin-questions'
  | 'admin-reviews'
  | 'admin-my-schedule'
  | 'admin-professionals'
  | 'admin-my-data'

export type AppView = ClientView | AdminView