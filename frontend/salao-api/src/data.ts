import type { Service, Appointment, ClientQuestion, Review } from './types'

export const SERVICES: Service[] = [
  {
    id: 's1',
    name: 'Corte Feminino',
    description:
      'Corte personalizado com técnica e cuidado, incluindo lavagem, escova e acabamento. Análise do formato do rosto para o corte ideal.',
    price: 85,
    duration: 60,
    category: 'Cabelo',
    popular: true,
  },
  {
    id: 's2',
    name: 'Coloração Completa',
    description:
      'Coloração profissional com produtos de alta qualidade. Inclui hidratação pós-coloração para manter o brilho e a vitalidade dos fios.',
    price: 190,
    duration: 150,
    category: 'Cabelo',
    popular: true,
  },
  {
    id: 's3',
    name: 'Mechas & Luzes',
    description:
      'Técnica de iluminação dos fios para um visual moderno e natural. Personalizado de acordo com o tom de pele e preferência.',
    price: 240,
    duration: 180,
    category: 'Cabelo',
  },
  {
    id: 's4',
    name: 'Hidratação Capilar',
    description:
      'Tratamento intensivo para restaurar o brilho, maciez e vitalidade dos cabelos ressecados ou danificados.',
    price: 95,
    duration: 60,
    category: 'Cabelo',
  },
  {
    id: 's5',
    name: 'Manicure',
    description:
      'Cuidado completo das unhas das mãos com corte, lixamento, cutilagem, hidratação e esmaltação. Inclui esmalte comum ou gel.',
    price: 45,
    duration: 50,
    category: 'Unhas',
    popular: true,
  },
  {
    id: 's6',
    name: 'Pedicure',
    description:
      'Tratamento completo para os pés com esfoliação, hidratação, corte, lixamento e esmaltação. Deixa seus pés macios e bonitos.',
    price: 60,
    duration: 60,
    category: 'Unhas',
  },
  {
    id: 's7',
    name: 'Design de Sobrancelhas',
    description:
      'Modelagem precisa das sobrancelhas por linha ou cera, com henna opcional. Realça o olhar e define a expressão do rosto.',
    price: 40,
    duration: 30,
    category: 'Estética',
    popular: true,
  },
  {
    id: 's8',
    name: 'Maquiagem Social',
    description:
      'Maquiagem profissional para eventos, festas e ocasiões especiais. Inclui preparação da pele e técnica personalizada.',
    price: 130,
    duration: 60,
    category: 'Estética',
  },
]

const getService = (id: string) => SERVICES.find((s) => s.id === id)!

export const APPOINTMENTS: Appointment[] = [
  {
    id: 'a1',
    clientName: 'Ana Luíza Santos',
    clientPhone: '(11) 98765-4321',
    clientEmail: 'ana.luiza@email.com',
    service: getService('s1'),
    date: '2026-09-07',
    time: '09:00',
    status: 'confirmado',
    createdAt: '2026-09-04T10:00:00',
  },
  {
    id: 'a2',
    clientName: 'Mariana Costa',
    clientPhone: '(11) 91234-5678',
    clientEmail: 'mariana@email.com',
    service: getService('s5'),
    date: '2026-09-07',
    time: '10:00',
    status: 'agendado',
    notes: 'Prefere esmalte gel, tom nude',
    createdAt: '2026-09-05T14:30:00',
  },
  {
    id: 'a3',
    clientName: 'Camila Rodrigues',
    clientPhone: '(11) 97654-3210',
    clientEmail: 'camila.r@email.com',
    service: getService('s2'),
    date: '2026-09-07',
    time: '11:00',
    status: 'confirmado',
    notes: 'Loiro platinado, usando decoloração',
    createdAt: '2026-09-03T09:15:00',
  },
  {
    id: 'a4',
    clientName: 'Fernanda Lima',
    clientPhone: '(11) 99887-6655',
    clientEmail: 'fernanda.lima@email.com',
    service: getService('s7'),
    date: '2026-09-07',
    time: '14:00',
    status: 'agendado',
    createdAt: '2026-09-06T11:00:00',
  },
  {
    id: 'a5',
    clientName: 'Juliana Mendes',
    clientPhone: '(11) 95544-3322',
    clientEmail: 'ju.mendes@email.com',
    service: getService('s8'),
    date: '2026-09-07',
    time: '15:00',
    status: 'reagendado',
    notes: 'Reagendado do dia 05/09',
    createdAt: '2026-09-02T16:00:00',
  },
  {
    id: 'a6',
    clientName: 'Beatriz Oliveira',
    clientPhone: '(11) 98833-2211',
    clientEmail: 'bea.oli@email.com',
    service: getService('s3'),
    date: '2026-09-08',
    time: '09:30',
    status: 'agendado',
    createdAt: '2026-09-06T10:20:00',
  },
  {
    id: 'a7',
    clientName: 'Patrícia Souza',
    clientPhone: '(11) 92255-8844',
    clientEmail: 'pat.souza@email.com',
    service: getService('s6'),
    date: '2026-09-08',
    time: '10:30',
    status: 'agendado',
    createdAt: '2026-09-06T12:00:00',
  },
  {
    id: 'a8',
    clientName: 'Larissa Ferreira',
    clientPhone: '(11) 93366-7799',
    clientEmail: 'lari.f@email.com',
    service: getService('s4'),
    date: '2026-09-06',
    time: '14:30',
    status: 'concluido',
    createdAt: '2026-09-03T15:00:00',
  },
  {
    id: 'a9',
    clientName: 'Rafaela Martins',
    clientPhone: '(11) 94477-8800',
    clientEmail: 'rafa.m@email.com',
    service: getService('s1'),
    date: '2026-09-06',
    time: '11:00',
    status: 'concluido',
    createdAt: '2026-09-04T08:30:00',
  },
  {
    id: 'a10',
    clientName: 'Carla Pereira',
    clientPhone: '(11) 96655-4433',
    clientEmail: 'carla.p@email.com',
    service: getService('s2'),
    date: '2026-09-05',
    time: '09:00',
    status: 'cancelado',
    notes: 'Cancelado pela cliente',
    createdAt: '2026-09-01T14:00:00',
  },
  {
    id: 'a11',
    clientName: 'Vanessa Alves',
    clientPhone: '(11) 97788-5566',
    clientEmail: 'van.alves@email.com',
    service: getService('s5'),
    date: '2026-09-09',
    time: '10:00',
    status: 'agendado',
    createdAt: '2026-09-07T09:00:00',
  },
  {
    id: 'a12',
    clientName: 'Isabela Nascimento',
    clientPhone: '(11) 91122-9900',
    clientEmail: 'isa.n@email.com',
    service: getService('s7'),
    date: '2026-09-09',
    time: '13:30',
    status: 'agendado',
    createdAt: '2026-09-07T11:30:00',
  },
]

export const CLIENT_QUESTIONS: ClientQuestion[] = [
  {
    id: 'q1',
    clientName: 'Sophia Lima',
    clientPhone: '(11) 99911-8822',
    question:
      'Qual é a duração média do procedimento de mechas com descoloração? Tenho o cabelo muito comprido.',
    answer:
      'Olá, Sophia! Para cabelos compridos, o processo pode levar de 3h a 4h30, dependendo da quantidade e do estado do cabelo. Recomendamos reservar um dia tranquilo para o procedimento.',
    createdAt: '2026-09-05T10:00:00',
    status: 'respondido',
  },
  {
    id: 'q2',
    clientName: 'Amanda Costa',
    clientPhone: '(11) 98833-7766',
    question:
      'Vocês fazem progressiva vegana? Tenho alergia a formol e estou procurando opções mais naturais.',
    createdAt: '2026-09-06T14:30:00',
    status: 'pendente',
  },
  {
    id: 'q3',
    clientName: 'Tatiana Borges',
    clientPhone: '(11) 97744-6655',
    question: 'Posso agendar manicure e pedicure no mesmo dia? Quanto tempo ficaria no salão?',
    answer:
      'Claro, Tatiana! Você pode agendar os dois juntos. O tempo total seria de aproximadamente 1h50. Selecione os dois serviços ao fazer o agendamento.',
    createdAt: '2026-09-06T16:00:00',
    status: 'respondido',
  },
  {
    id: 'q4',
    clientName: 'Renata Campos',
    clientPhone: '(11) 96655-3344',
    question: 'Como funciona o processo de coloração? Preciso lavar o cabelo antes de vir ao salão?',
    createdAt: '2026-09-07T09:30:00',
    status: 'pendente',
  },
  {
    id: 'q5',
    clientName: 'Giovana Freitas',
    clientPhone: '(11) 95566-2233',
    question: 'Vocês aceitam crianças para corte? Minha filha tem 7 anos.',
    answer:
      'Adoramos crianças! Temos horários especiais para os pequeninos. Entre em contato pelo WhatsApp para combinarmos.',
    createdAt: '2026-09-07T11:00:00',
    status: 'respondido',
  },
]

export const REVIEWS: Review[] = [
  {
    id: 'r1',
    clientName: 'Ana Luíza Santos',
    service: 'Corte Feminino',
    rating: 5,
    comment:
      'Simplesmente apaixonada! A profissional entendeu exatamente o que eu queria. O corte ficou perfeito. Com certeza voltarei!',
    date: '2026-08-28',
  },
  {
    id: 'r2',
    clientName: 'Mariana Vieira',
    service: 'Coloração Completa',
    rating: 5,
    comment:
      'Ótimo atendimento do início ao fim. A coloração ficou exatamente como eu sonhava. Produtos de qualidade e resultado incrível!',
    date: '2026-09-01',
  },
  {
    id: 'r3',
    clientName: 'Camila Rocha',
    service: 'Manicure',
    rating: 4,
    comment:
      'Manicure cuidadosa e atenciosa. Durou mais de duas semanas sem lascar. Só achei o tempo de espera um pouco longo, mas o resultado compensa.',
    date: '2026-09-02',
  },
  {
    id: 'r4',
    clientName: 'Larissa Ferreira',
    service: 'Hidratação Capilar',
    rating: 5,
    comment:
      'Meu cabelo estava muito ressecado e depois da hidratação ficou completamente transformado! Macio, brilhoso. Adorei o ambiente do salão.',
    date: '2026-09-03',
  },
  {
    id: 'r5',
    clientName: 'Bianca Torres',
    service: 'Design de Sobrancelhas',
    rating: 5,
    comment:
      'Ficou lindo! A profissional tem um olhar muito apurado para o design ideal de cada rosto. Ficou natural e bem definido. Amei!',
    date: '2026-09-04',
  },
  {
    id: 'r6',
    clientName: 'Patrícia Moura',
    service: 'Mechas & Luzes',
    rating: 4,
    comment:
      'Resultado muito bom! As mechas ficaram naturais e o tom ficou lindo. Profissionais muito simpáticas e atenciosas.',
    date: '2026-09-05',
  },
]

export const TIME_SLOTS = [
  '09:00',
  '09:30',
  '10:00',
  '10:30',
  '11:00',
  '11:30',
  '13:00',
  '13:30',
  '14:00',
  '14:30',
  '15:00',
  '15:30',
  '16:00',
  '16:30',
  '17:00',
  '17:30',
]

export const UNAVAILABLE_SLOTS: Record<string, string[]> = {
  '2026-09-07': ['09:00', '10:00', '11:00', '14:00', '15:00'],
  '2026-09-08': ['09:30', '10:30'],
  '2026-09-09': ['10:00', '13:30'],
  '2026-09-11': TIME_SLOTS,
}

export const BUSINESS_HOURS = [
  { day: 'Segunda-feira', open: true, start: '09:00', end: '19:00' },
  { day: 'Terça-feira', open: true, start: '09:00', end: '19:00' },
  { day: 'Quarta-feira', open: true, start: '09:00', end: '19:00' },
  { day: 'Quinta-feira', open: true, start: '09:00', end: '19:00' },
  { day: 'Sexta-feira', open: true, start: '09:00', end: '20:00' },
  { day: 'Sábado', open: true, start: '08:00', end: '18:00' },
  { day: 'Domingo', open: false, start: '09:00', end: '14:00' },
]
