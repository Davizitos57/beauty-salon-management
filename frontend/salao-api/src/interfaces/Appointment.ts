import type { BackendAppointmentStatus } from "./AppointmentAction";
import { Client } from "./Client";

/** Corpo do POST /appointments. */
export interface AppointmentCreateRequest {
  client: Client;
  observations?: string;
  items: AppointmentItemCreateRequest[];
}

export interface AppointmentItemCreateRequest {
  serviceId: string;
  /** Omitido = o backend escolhe o primeiro profissional livre */
  professionalId?: string | null;
  /** ISO, ex.: "2026-12-01" */
  date: string;
  /** "HH:mm" ou "HH:mm:ss" */
  startTime: string;
  observation?: string | null;
}

export interface AppointmentCreatedItem {
  id: string;
  serviceId: string;
  serviceName: string;
  professionalId: string;
  professionalName: string;
  /** LocalDateTime, ex.: "2026-12-01T09:00:00" */
  startDateTime: string;
  endDateTime: string;
  plannedDuration: number;
  appliedPrice: number;
  status: string;
  observation: string | null;
}

/** Resposta do POST /appointments e do PATCH /appointments/{id}/reschedule. */
export interface AppointmentCreated {
  id: string;
  reservationCode: string;
  client: {
    id: string;
    name: string;
    cellphoneNumber: string;
    email: string | null;
  };
  status: BackendAppointmentStatus;
  generalObservation: string | null;
  createdAt: string;
  items: AppointmentCreatedItem[];
  totalPrice: number;
}

/** Corpo do PATCH /appointments/{id}/reschedule. */
export interface AppointmentRescheduleRequest {
  /** ISO, ex.: "2026-12-02" */
  date: string;
  /** "HH:mm" ou "HH:mm:ss" */
  startTime: string;
  reason?: string;
}
