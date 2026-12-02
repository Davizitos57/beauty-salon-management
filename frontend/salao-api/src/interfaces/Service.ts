export interface Service{
    id: string;
    name: string;
    category: 'HAIR' | 'NAILS' | 'AESTHETIC' | 'EYEBROW';
    description: string;
    observations: string;
    price: number;
    duration: number;
    popular: boolean;
    active: boolean;
}