export interface AvailabilityResponse {
    date: Date,
    serviceId: string,
    durationMinutes: number,
    availableTimes: string[]
}