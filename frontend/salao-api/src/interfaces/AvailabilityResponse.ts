export interface AvailabilityResponse {
    date: string,
    serviceId: string,
    durationMinutes: number,
    availableTimes: string[],
    serviceIds?: string[]
}
