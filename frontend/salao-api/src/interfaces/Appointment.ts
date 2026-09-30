import { AppointmentStatus } from "@/types";
import { Client } from "./Client";
import { Professional } from "./Professional";
import { Service } from "./Service";

export interface Appointment {
  id: string;
  service: Service;
  client: Client;
  date: string;
  time: string;
  observations?: string;
  status: AppointmentStatus;
}

export interface AppointmentRequest {
  serviceId: string;
  client: Client;
  date: string;
  startTime: string;
  observations?: string;
  status?: AppointmentStatus;
}