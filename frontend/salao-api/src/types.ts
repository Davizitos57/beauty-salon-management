export type AppointmentStatus =
  | 'agendado'
  | 'pendente_confirmacao'
  | 'confirmado'
  | 'concluido'
  | 'cancelado'
  | 'reagendado'

export interface Service {
  id: string
  name: string
  description: string
  price: number
  duration: number
  category: 'Cabelo' | 'Unhas' | 'Estética'
  popular?: boolean
}

export interface Appointment {
  id: string
  clientName: string
  clientPhone: string
  clientEmail: string
  service: Service
  date: string
  time: string
  status: AppointmentStatus
  notes?: string
  createdAt: string
}

export interface Review {
  id: string
  clientName: string
  service: string
  rating: number
  comment: string
  date: string
}

export type ClientView = 'home' | 'services' | 'booking' | 'questions'
export type AdminView =
  | 'admin-login'
  | 'admin-dashboard'
  | 'admin-schedule'
  | 'admin-manage-services'
  | 'admin-questions'
  | 'admin-reviews'
export type AppView = ClientView | AdminView
