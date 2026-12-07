export interface Profile {
  name: string
  email: string
  cellphoneNumber: string
}

export interface ProfessionalPayload extends Profile {
  serviceIds: string[]
  admin: boolean
}

/** O que quem não é admin recebe sobre as colegas */
export interface Colleague {
  id: string
  name: string
  cellphoneNumber: string
  serviceIds: string[]
}

export interface Professional extends ProfessionalPayload {
  id: string
  active: boolean
  mustChangePassword: boolean
}
