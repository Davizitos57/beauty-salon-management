import { useEffect, useState } from 'react'
import type { AppointmentStatus } from '../../types'
import { StatusBadge, Button, Avatar, Input, Textarea } from '../../components/ui'
import { Service } from '@/interfaces/Service'
import type { AppointmentCreated } from '@/interfaces/Appointment'
import type { AgendaAppointment, AgendaDay } from '@/interfaces/Agenda'
import type { BackendAppointmentStatus } from '@/interfaces/AppointmentAction'
import { useAgenda } from '@/hooks/useAgenda'
import { useAppointmentStatusMutate } from '@/hooks/useAppointmentStatusMutate'
import { useAppointmentMutate } from '@/hooks/useAppointmentMutate'
import { useAppointmentReschedule } from '@/hooks/useAppointmentReschedule'
import { useAvailability } from '@/hooks/useAvailability'
import { useRescheduleAvailability } from '@/hooks/useRescheduleAvailability'
import { useServiceProfessionals } from '@/hooks/useServiceProfessionals'
import { getApiErrorMessage } from '@/utils/apiError'
import { formatPhone, onlyDigits } from '@/utils/phone'
import { toBackendStatus, toFrontStatus } from '@/utils/appointmentStatus'
import { MAX_SERVICES, buildSchedule, buildSequentialItems, summarizeSelection } from '@/utils/sequentialItems'

interface ScheduleProps {
  services: Service[] | undefined
  selectedAppointmentId: string | null
  onSelectAppointment: (id: string | null) => void
  /** Dia (ISO) em que a agenda abre; padrão: hoje */
  initialDate?: string
  initialView?: ScheduleView
  /** Preenchido quando quem usa a agenda é uma profissional */
  professional?: LoggedProfessional
}

interface LoggedProfessional {
  id: string
  serviceIds: string[]
}

export type ScheduleView = 'daily' | 'weekly'
type PanelMode = 'detail' | 'new-appointment' | null

const MONTH_NAMES = [
  'Jan', 'Fev', 'Mar', 'Abr', 'Mai', 'Jun',
  'Jul', 'Ago', 'Set', 'Out', 'Nov', 'Dez',
]
const MONTH_NAMES_FULL = [
  'Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho',
  'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro',
]
const DAY_NAMES_SHORT = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb']
const DAY_NAMES_LONG = [
  'domingo', 'segunda-feira', 'terça-feira', 'quarta-feira',
  'quinta-feira', 'sexta-feira', 'sábado',
]

function toDateStr(d: Date) {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function parseDateStr(s: string): Date {
  const [y, m, d] = s.split('-').map(Number)
  return new Date(y, m - 1, d)
}

function fmtDateLong(dateStr: string) {
  const d = parseDateStr(dateStr)
  return `${DAY_NAMES_LONG[d.getDay()]}, ${d.getDate()} de ${MONTH_NAMES_FULL[d.getMonth()]}`
}

function fmtDateShort(dateStr: string) {
  const d = parseDateStr(dateStr)
  return `${String(d.getDate()).padStart(2, '0')}/${String(d.getMonth() + 1).padStart(2, '0')}`
}

function fmtDuration(min: number) {
  if (min < 60) return `${min} min`
  return `${Math.floor(min / 60)}h${min % 60 ? `${min % 60}min` : ''}`
}

const fmtTime = (t: string) => t.slice(0, 5)

const fmtMoney = (v: number) => `R$ ${v.toFixed(2).replace('.', ',')}`

const STATUS_OPTIONS: { value: AppointmentStatus | 'todos'; label: string }[] = [
  { value: 'todos', label: 'Todos' },
  { value: 'agendado', label: 'Agendado' },
  { value: 'pendente_confirmacao', label: 'Aguardando confirmação' },
  { value: 'confirmado', label: 'Confirmado' },
  { value: 'concluido', label: 'Concluído' },
  { value: 'cancelado', label: 'Cancelado' },
  { value: 'reagendado', label: 'Reagendado' },
]

const WEEK_CARD_COLORS: Record<BackendAppointmentStatus, string> = {
  SCHEDULED: 'bg-info/10 text-info',
  PENDING_CONFIRMATION: 'bg-warning/10 text-warning-foreground',
  CONFIRMED: 'bg-success/10 text-success',
  CONCLUDED: 'bg-muted text-muted-foreground',
  RESCHEDULED: 'bg-warning/15 text-warning-foreground',
  DENIED: 'bg-destructive/10 text-destructive',
}

// ─── New Appointment Form ────────────────────────────────────────────────────

interface NewApptFormData {
  clientName: string
  clientPhone: string
  clientEmail: string
  serviceIds: string[]
  professionalId: string
  date: string
  time: string
  notes: string
}

const EMPTY_FORM: NewApptFormData = {
  clientName: '',
  clientPhone: '',
  clientEmail: '',
  serviceIds: [],
  professionalId: '',
  date: '',
  time: '',
  notes: '',
}

interface NewAppointmentPanelProps {
  services: Service[]
  defaultDate: string
  onCreated: (created: AppointmentCreated) => void
  onClose: () => void
  professional?: LoggedProfessional
}

function NewAppointmentPanel({
  services,
  defaultDate,
  onCreated,
  onClose,
  professional,
}: NewAppointmentPanelProps) {
  const [form, setForm] = useState<NewApptFormData>({ ...EMPTY_FORM, date: defaultDate })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [submitError, setSubmitError] = useState('')

  const { mutateAsync, isPending } = useAppointmentMutate()
  const selectedServices = form.serviceIds
    .map((id) => services.find((s) => s.id === id))
    .filter((s): s is Service => !!s)
  const singleServiceId = form.serviceIds.length === 1 ? form.serviceIds[0] : ''
  const summary = summarizeSelection(selectedServices)
  const schedule = form.time ? buildSchedule(selectedServices, form.time) : []

  const { data: professionals = [] } = useServiceProfessionals(professional ? '' : singleServiceId)
  const { data: availability, isLoading: loadingSlots } = useAvailability(
    form.serviceIds,
    form.date,
    professional?.id ?? (form.professionalId || undefined),
  )
  const slots = availability?.availableTimes ?? []

  const toggleService = (id: string) => {
    setForm((p) => {
      const selected = p.serviceIds.includes(id)
      if (!selected && p.serviceIds.length >= MAX_SERVICES) return p
      const serviceIds = selected ? p.serviceIds.filter((x) => x !== id) : [...p.serviceIds, id]
      return { ...p, serviceIds, professionalId: '', time: '' }
    })
    if (errors.serviceId) setErrors((p) => ({ ...p, serviceId: '' }))
  }

  const handlePhoneChange = (value: string) => {
    setForm((p) => ({ ...p, clientPhone: formatPhone(value) }))
    if (errors.clientPhone) setErrors((p) => ({ ...p, clientPhone: '' }))
  }

  const validate = () => {
    const errs: Record<string, string> = {}
    if (!form.clientName.trim()) errs.clientName = 'Nome é obrigatório'
    if (!form.clientPhone.trim()) errs.clientPhone = 'Telefone é obrigatório'
    else if (onlyDigits(form.clientPhone).length < 10)
      errs.clientPhone = 'Telefone inválido'
    if (form.serviceIds.length === 0) errs.serviceId = 'Selecione pelo menos um serviço'
    if (!form.date) errs.date = 'Selecione uma data'
    if (!form.time) errs.time = 'Selecione um horário'
    setErrors(errs)
    return Object.keys(errs).length === 0
  }

  const handleSubmit = async () => {
    if (!validate()) return
    setSubmitError('')
    try {
      // sem "status": o encaixe nasce como agendado, como qualquer outro agendamento
      const created = await mutateAsync({
        client: {
          name: form.clientName.trim(),
          cellphoneNumber: onlyDigits(form.clientPhone),
          email: form.clientEmail.trim(),
        },
        observations: form.notes || undefined,
        items:
          form.serviceIds.length === 1
            ? [
                {
                  serviceId: form.serviceIds[0],
                  professionalId: professional?.id ?? (form.professionalId || undefined),
                  date: form.date,
                  startTime: form.time,
                },
              ]
            : buildSequentialItems(selectedServices, form.date, form.time).map((item) =>
                professional ? { ...item, professionalId: professional.id } : item,
              ),
      })
      onCreated(created)
    } catch (error) {
      setSubmitError(getApiErrorMessage(error, 'Não foi possível criar o encaixe. Tente novamente.'))
      setForm((p) => ({ ...p, time: '' }))
    }
  }

  return (
    <div className="flex flex-col h-full">
      <div className="flex items-center justify-between px-4 py-4 border-b border-border shrink-0">
        <div>
          <h3 className="font-semibold text-foreground">Novo Encaixe</h3>
          <p className="text-xs text-muted-foreground mt-0.5">Agendamento manual</p>
        </div>
        <button
          onClick={onClose}
          className="size-8 flex items-center justify-center rounded-lg hover:bg-muted text-muted-foreground"
        >
          <svg className="size-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
          </svg>
        </button>
      </div>

      <div className="flex-1 overflow-y-auto p-4 space-y-4">
        {/* Client data */}
        <div>
          <div className="text-xs font-semibold text-muted-foreground uppercase tracking-wider mb-3">
            Dados da cliente
          </div>
          <div className="space-y-3">
            <Input
              label="Nome completo"
              placeholder="Ana Luíza Santos"
              required
              value={form.clientName}
              onChange={(e) => {
                setForm((p) => ({ ...p, clientName: e.target.value }))
                if (errors.clientName) setErrors((p) => ({ ...p, clientName: '' }))
              }}
              error={errors.clientName}
            />
            <Input
              label="Telefone / WhatsApp"
              placeholder="(11) 99999-9999"
              required
              value={form.clientPhone}
              onChange={(e) => handlePhoneChange(e.target.value)}
              error={errors.clientPhone}
              inputMode="tel"
            />
            <Input
              label="E-mail"
              placeholder="ana@email.com"
              type="email"
              value={form.clientEmail}
              onChange={(e) => setForm((p) => ({ ...p, clientEmail: e.target.value }))}
              hint="Opcional"
            />
          </div>
        </div>

        {/* Service */}
        <div>
          <div className="text-xs font-semibold text-muted-foreground uppercase tracking-wider mb-1">
            Serviços
          </div>
          <p className="text-xs text-muted-foreground mb-3">
            Escolha um ou mais; são feitos em sequência (máx. {MAX_SERVICES}).
          </p>
          <div className="space-y-1.5">
            {services
              .filter((s) => s.active !== false && (!professional || professional.serviceIds.includes(s.id)))
              .map((s) => {
              const selected = form.serviceIds.includes(s.id)
              return (
                <button
                  key={s.id}
                  type="button"
                  aria-pressed={selected}
                  disabled={!selected && form.serviceIds.length >= MAX_SERVICES}
                  onClick={() => toggleService(s.id)}
                  className={`w-full text-left px-3 py-2.5 rounded-lg border text-sm transition-all disabled:opacity-50 ${
                    selected
                      ? 'border-primary bg-primary/5'
                      : 'border-border bg-card hover:border-primary/40'
                  }`}
                >
                  <div className="flex items-center justify-between gap-3">
                    <span
                      aria-hidden="true"
                      className={`size-4 shrink-0 rounded border flex items-center justify-center ${
                        selected ? 'bg-primary border-primary text-primary-foreground' : 'border-border bg-card'
                      }`}
                    >
                      {selected && (
                        <svg className="size-3" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={3} d="M5 13l4 4L19 7" />
                        </svg>
                      )}
                    </span>
                    <div className="flex-1 min-w-0">
                      <span className="font-medium text-foreground">{s.name}</span>
                      <span className="text-muted-foreground text-xs ml-2">{fmtDuration(s.duration)}</span>
                    </div>
                    <span className="text-sm font-semibold text-foreground shrink-0">
                      R$ {s.price.toFixed(0)}
                    </span>
                  </div>
                </button>
              )
            })}
            {errors.serviceId && (
              <p className="text-xs text-destructive">{errors.serviceId}</p>
            )}
          </div>
          {summary.count > 0 && (
            <div className="mt-2 text-xs text-muted-foreground" aria-live="polite">
              {summary.count} {summary.count === 1 ? 'serviço' : 'serviços'} · {fmtDuration(summary.totalDuration)} ·
              R$ {summary.totalPrice.toFixed(2).replace('.', ',')}
            </div>
          )}
        </div>

        {/* Professional */}
        {!professional && form.serviceIds.length > 1 && (
          <p className="text-xs text-muted-foreground">
            Com mais de um serviço, o sistema escolhe a profissional livre de cada serviço.
          </p>
        )}
        {!professional && singleServiceId && (
          <div>
            <div className="text-xs font-semibold text-muted-foreground uppercase tracking-wider mb-3">
              Profissional
            </div>
            <select
              aria-label="Profissional"
              value={form.professionalId}
              onChange={(e) => setForm((p) => ({ ...p, professionalId: e.target.value, time: '' }))}
              className="w-full h-10 px-3 rounded-lg border border-border bg-card text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/40"
            >
              <option value="">Sem preferência</option>
              {professionals.map((pro) => (
                <option key={pro.id} value={pro.id}>
                  {pro.name}
                </option>
              ))}
            </select>
          </div>
        )}

        {/* Date & time */}
        <div>
          <div className="text-xs font-semibold text-muted-foreground uppercase tracking-wider mb-3">
            Data e horário
          </div>
          <div className="space-y-3">
            <div className="space-y-1">
              <label className="text-sm font-medium text-foreground">
                Data <span className="text-primary">*</span>
              </label>
              <input
                type="date"
                value={form.date}
                min={toDateStr(new Date())}
                onChange={(e) => {
                  setForm((p) => ({ ...p, date: e.target.value, time: '' }))
                  if (errors.date) setErrors((p) => ({ ...p, date: '' }))
                }}
                className={`w-full h-10 px-3 rounded-lg border text-sm bg-card focus:outline-none focus:ring-2 focus:ring-primary/40 focus:border-primary ${
                  errors.date ? 'border-destructive' : 'border-border'
                }`}
              />
              {errors.date && <p className="text-xs text-destructive">{errors.date}</p>}
            </div>

            {form.date && (
              <div className="space-y-2">
                <label className="text-sm font-medium text-foreground">
                  Horário <span className="text-primary">*</span>
                </label>
                {form.serviceIds.length === 0 ? (
                  <div className="p-3 bg-muted rounded-lg text-xs text-muted-foreground text-center">
                    Selecione um serviço para ver os horários livres.
                  </div>
                ) : loadingSlots ? (
                  <div className="text-xs text-muted-foreground">Carregando horários...</div>
                ) : slots.length === 0 ? (
                  <div className="p-3 bg-destructive/10 border border-destructive/20 rounded-lg text-xs text-destructive text-center">
                    {form.serviceIds.length > 1
                      ? `Esses serviços juntos (${fmtDuration(summary.totalDuration)}) não cabem neste dia. Escolha outra data ou retire um serviço.`
                      : 'Sem horários disponíveis neste dia. Escolha outra data.'}
                  </div>
                ) : (
                  <div className="grid grid-cols-3 gap-1.5">
                    {slots.map((time) => (
                      <button
                        key={time}
                        onClick={() => {
                          setForm((p) => ({ ...p, time }))
                          if (errors.time) setErrors((p) => ({ ...p, time: '' }))
                        }}
                        className={`py-2 rounded-lg text-xs font-medium transition-all ${
                          form.time === time
                            ? 'bg-primary text-primary-foreground'
                            : 'bg-card border border-border hover:border-primary text-foreground'
                        }`}
                      >
                        {time.slice(0, 5)}
                      </button>
                    ))}
                  </div>
                )}
                {schedule.length > 1 && (
                  <ul className="p-2 bg-muted rounded-lg text-xs text-muted-foreground space-y-0.5">
                    {schedule.map((slot) => (
                      <li key={slot.service.id} className="flex justify-between gap-2">
                        <span>{slot.service.name}</span>
                        <span>
                          {slot.start}–{slot.end}
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
                {errors.time && <p className="text-xs text-destructive">{errors.time}</p>}
              </div>
            )}
          </div>
        </div>

        {/* Notes */}
        <Textarea
          label="Observações"
          placeholder="Ex: cliente solicita produto específico, alergia..."
          rows={2}
          value={form.notes}
          onChange={(e) => setForm((p) => ({ ...p, notes: e.target.value }))}
          hint="Opcional"
        />
      </div>

      <div className="p-4 border-t border-border shrink-0 space-y-2">
        {submitError && (
          <p role="alert" className="text-sm text-destructive">
            {submitError}
          </p>
        )}
        <Button size="sm" className="w-full" loading={isPending} onClick={handleSubmit}>
          Confirmar Encaixe
        </Button>
        <Button size="sm" variant="outline" className="w-full" onClick={onClose}>
          Cancelar
        </Button>
      </div>
    </div>
  )
}

// ─── Appointment Detail Panel ────────────────────────────────────────────────

interface DetailPanelProps {
  appointment: AgendaAppointment
  onClose: () => void
  /** Chamado após reagendar, com a nova data (ISO) e se a cliente tem e-mail para ser avisada */
  onRescheduled: (newDate: string, clientHasEmail: boolean) => void
  /** Chamado após confirmar, concluir ou cancelar com sucesso */
  onStatusChanged: (status: BackendAppointmentStatus, notice: string) => void
}

function DetailPanel({ appointment, onClose, onRescheduled, onStatusChanged }: DetailPanelProps) {
  const statusMutation = useAppointmentStatusMutate()
  const rescheduleMutation = useAppointmentReschedule()
  const [rescheduleMode, setRescheduleMode] = useState(false)
  const [newDate, setNewDate] = useState('')
  const [newTime, setNewTime] = useState('')
  const [reason, setReason] = useState('')
  const [rescheduleError, setRescheduleError] = useState('')
  const [changingTo, setChangingTo] = useState<BackendAppointmentStatus | null>(null)
  const status = appointment.status
  const clientEmail = appointment.client?.email?.trim() || ''

  const {
    data: availability,
    isLoading: loadingSlots,
    refetch: refetchSlots,
  } = useRescheduleAvailability(rescheduleMode ? appointment.id : '', newDate)
  const slots = availability?.availableTimes ?? []

  const closeReschedule = () => {
    setRescheduleMode(false)
    setNewDate('')
    setNewTime('')
    setReason('')
    setRescheduleError('')
  }

  const handleReschedule = async () => {
    if (!newDate || !newTime) return
    setRescheduleError('')
    try {
      await rescheduleMutation.mutateAsync({
        id: appointment.id,
        date: newDate,
        startTime: newTime,
        reason: reason.trim() || undefined,
      })
      closeReschedule()
      onRescheduled(newDate, clientEmail !== '')
    } catch (error) {
      setRescheduleError(getApiErrorMessage(error, 'Não foi possível reagendar. Tente novamente.'))
      setNewTime('')
      void refetchSlots()
    }
  }

  const changeStatus = (next: BackendAppointmentStatus) => {
    setChangingTo(next)
    statusMutation.mutate(
      { id: appointment.id, status: next },
      {
        onSuccess: (result: { clientNotified?: boolean | null } | undefined) =>
          onStatusChanged(next, notificationNotice(result?.clientNotified)),
      },
    )
  }

  const notificationNotice = (clientNotified: boolean | null | undefined) => {
    if (clientNotified === true) return 'A cliente foi avisada por e-mail.'
    if (clientNotified === false) {
      const phone = appointment.client?.cellphoneNumber
      return `Avise a cliente por telefone ou WhatsApp${phone ? ` (${phone})` : ''}.`
    }
    return ''
  }

  const openReschedule = () => {
    // atendimento dividido: o dia é o mesmo, só o horário muda
    if (appointment.shared) setNewDate(appointment.date)
    setRescheduleMode(true)
  }

  // o backend também aceita confirmar a partir de "reagendado" (ex.: a cliente confirmou por telefone)
  const canConfirm =
    status === 'SCHEDULED' || status === 'PENDING_CONFIRMATION' || status === 'RESCHEDULED'
  const canConclude = status === 'CONFIRMED' || status === 'RESCHEDULED'
  const isFinal = status === 'CONCLUDED' || status === 'DENIED'
  // só agendamentos futuros podem ser reagendados (o backend também valida)
  const [openedAt] = useState(() => Date.now())
  const isFuture = new Date(`${appointment.date}T${appointment.startTime}`).getTime() > openedAt
  const canReschedule = !isFinal && isFuture

  return (
    <div className="flex flex-col h-full">
      <div className="flex items-center justify-between px-4 py-4 border-b border-border shrink-0">
        <div>
          <h3 className="font-semibold text-foreground">Detalhes</h3>
          <p className="text-xs text-muted-foreground mt-0.5">
            Atendimento {appointment.reservationCode ?? `#${appointment.id}`}
          </p>
        </div>
        <button
          onClick={onClose}
          aria-label="Fechar detalhes"
          className="size-8 flex items-center justify-center rounded-lg hover:bg-muted text-muted-foreground"
        >
          <svg className="size-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
          </svg>
        </button>
      </div>

      <div className="flex-1 overflow-y-auto p-4 space-y-4">
        {/* Client */}
        <div className="flex items-center gap-3 p-3 bg-secondary rounded-xl">
          <Avatar name={appointment.client?.name ?? '?'} size="lg" />
          <div className="min-w-0">
            <div className="font-semibold text-foreground truncate">{appointment.client?.name}</div>
            <div className="text-sm text-muted-foreground">{appointment.client?.cellphoneNumber}</div>
            {appointment.client?.email && (
              <div className="text-xs text-muted-foreground truncate">{appointment.client.email}</div>
            )}
          </div>
        </div>

        {/* Info */}
        <div className="space-y-2.5 text-sm">
          {[
            { label: 'Data', value: fmtDateLong(appointment.date) },
            {
              label: 'Horário',
              value: `${fmtTime(appointment.startTime)} – ${fmtTime(appointment.endTime)}`,
            },
            {
              label: 'Duração',
              value: appointment.durationMinutes != null ? fmtDuration(appointment.durationMinutes) : '—',
            },
            { label: 'Valor', value: fmtMoney(appointment.totalPrice) },
          ].map(({ label, value }) => (
            <div key={label} className="flex justify-between">
              <span className="text-muted-foreground">{label}</span>
              <span className="font-medium text-foreground text-right capitalize">{value}</span>
            </div>
          ))}
          <div className="flex justify-between items-center pt-1 border-t border-border">
            <span className="text-muted-foreground">Status</span>
            <StatusBadge status={toFrontStatus(status)} />
          </div>
        </div>

        {/* Services */}
        <div className="border border-border rounded-xl p-3 space-y-2">
          <span className="text-xs font-semibold text-muted-foreground uppercase tracking-wider">
            Serviços
          </span>
          <ul className="space-y-2">
            {appointment.items.map((item) => (
              <li key={item.id} className="text-sm flex justify-between gap-3">
                <div className="min-w-0">
                  <div className="font-medium text-foreground truncate">{item.serviceName}</div>
                  {item.status === 'CANCELED' && (
                    <div className="text-xs font-medium text-destructive">Serviço cancelado</div>
                  )}
                  <div className="text-xs text-muted-foreground truncate">
                    {item.startDateTime.slice(11, 16)} · {item.professionalName}
                  </div>
                </div>
                {item.appliedPrice != null && (
                  <span className="text-foreground shrink-0">{fmtMoney(item.appliedPrice)}</span>
                )}
              </li>
            ))}
          </ul>
        </div>

        {/* Notes */}
        <div className="border border-border rounded-xl p-3 space-y-2">
          <span className="text-xs font-semibold text-muted-foreground uppercase tracking-wider">
            Observações
          </span>
          <p className="text-sm text-foreground">
            {appointment.generalObservation || (
              <span className="text-muted-foreground italic">Sem observações</span>
            )}
          </p>
        </div>

        {/* Reschedule form */}
        {rescheduleMode && (
          <div className="border border-border rounded-xl p-4 space-y-3 bg-muted">
            <div className="font-medium text-sm text-foreground">Reagendar para:</div>
            <div className="space-y-1">
              <label htmlFor="reschedule-date" className="text-xs text-muted-foreground">
                Nova data
              </label>
              <input
                id="reschedule-date"
                type="date"
                value={newDate}
                disabled={appointment.shared}
                min={toDateStr(new Date())}
                onChange={(e) => {
                  setNewDate(e.target.value)
                  setNewTime('')
                  setRescheduleError('')
                }}
                className="w-full h-9 px-3 text-sm rounded-lg border border-border bg-card focus:outline-none focus:ring-2 focus:ring-primary/40"
              />
            </div>
            {newDate && (
              <div className="space-y-1">
                <label className="text-xs text-muted-foreground">Novo horário</label>
                {loadingSlots ? (
                  <div className="text-xs text-muted-foreground">Carregando horários...</div>
                ) : slots.length === 0 ? (
                  <div className="text-xs text-destructive">
                    {appointment.items.length > 1
                      ? 'Nenhum horário comporta todos os serviços deste agendamento neste dia. Escolha outra data.'
                      : 'Sem horários livres neste dia. Escolha outra data.'}
                  </div>
                ) : (
                  <div className="grid grid-cols-3 gap-1.5">
                    {slots.map((time) => (
                      <button
                        key={time}
                        onClick={() => setNewTime(time)}
                        className={`py-1.5 rounded-md text-xs font-medium transition-all ${
                          newTime === time
                            ? 'bg-primary text-primary-foreground'
                            : 'bg-card border border-border hover:border-primary text-foreground'
                        }`}
                      >
                        {time.slice(0, 5)}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}
            {appointment.shared && (
              <p className="text-xs text-muted-foreground">
                Atendimento com mais de uma profissional: só o seu horário muda, e no mesmo dia.
              </p>
            )}
            {appointment.items.length > 1 && (
              <p className="text-xs text-muted-foreground">
                O horário escolhido é o do primeiro serviço; os demais acompanham, mantendo o intervalo entre
                eles. Só aparecem horários em que todos os serviços cabem.
              </p>
            )}
            <Textarea
              label="Motivo (opcional)"
              placeholder="Ex.: imprevisto da profissional"
              rows={2}
              maxLength={500}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              hint={clientEmail ? 'O motivo é enviado à cliente por e-mail.' : undefined}
            />
            <p className="text-xs text-muted-foreground">
              {clientEmail
                ? 'A cliente será avisada por e-mail.'
                : `Cliente sem e-mail cadastrado: avise por telefone ou WhatsApp${
                    appointment.client?.cellphoneNumber ? ` (${appointment.client.cellphoneNumber})` : ''
                  }.`}
            </p>
            {rescheduleError && (
              <p role="alert" className="text-sm text-destructive">
                {rescheduleError}
              </p>
            )}
            <div className="flex gap-2 pt-1">
              <Button
                size="sm"
                className="flex-1"
                loading={rescheduleMutation.isPending}
                disabled={!newDate || !newTime}
                onClick={() => void handleReschedule()}
              >
                Confirmar reagendamento
              </Button>
              <Button size="sm" variant="outline" onClick={closeReschedule}>
                Cancelar
              </Button>
            </div>
          </div>
        )}

        {statusMutation.isError && (
          <p role="alert" className="text-sm text-destructive">
            {getApiErrorMessage(statusMutation.error, 'Não foi possível atualizar o status. Tente novamente.')}
          </p>
        )}
      </div>

      {/* Actions */}
      {!isFinal && !rescheduleMode && (
        <div className="p-4 border-t border-border shrink-0 space-y-2">
          {canConfirm && (
            <Button
              size="sm"
              className="w-full"
              loading={statusMutation.isPending && changingTo === 'CONFIRMED'}
              disabled={statusMutation.isPending}
              onClick={() => changeStatus('CONFIRMED')}
            >
              Confirmar Atendimento
            </Button>
          )}
          {canConclude && (
            <Button
              size="sm"
              className="w-full bg-success text-success-foreground hover:opacity-90"
              loading={statusMutation.isPending && changingTo === 'CONCLUDED'}
              disabled={statusMutation.isPending}
              onClick={() => changeStatus('CONCLUDED')}
            >
              Marcar como Concluído
            </Button>
          )}
          {canReschedule && (
            <Button
              size="sm"
              variant="outline"
              className="w-full"
              disabled={statusMutation.isPending}
              onClick={openReschedule}
            >
              Reagendar
            </Button>
          )}
          <Button
            size="sm"
            variant="danger"
            className="w-full"
            loading={statusMutation.isPending && changingTo === 'DENIED'}
            disabled={statusMutation.isPending}
            onClick={() => {
              const warning = clientEmail
                ? 'A cliente receberá um e-mail.'
                : 'A cliente não tem e-mail: avise por telefone.'
              if (window.confirm(`Confirma o cancelamento deste agendamento? ${warning}`)) {
                changeStatus('DENIED')
              }
            }}
          >
            Cancelar Agendamento
          </Button>
        </div>
      )}
      {status === 'CONCLUDED' && (
        <div className="p-4 border-t border-border shrink-0">
          <div className="flex items-center gap-2 text-sm text-success">
            <svg className="size-4 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
            </svg>
            Atendimento concluído
          </div>
        </div>
      )}
    </div>
  )
}

// ─── Main Schedule Component ─────────────────────────────────────────────────

export default function Schedule({
  services,
  selectedAppointmentId,
  onSelectAppointment,
  initialDate,
  initialView = 'daily',
  professional,
}: ScheduleProps) {
  const [view, setView] = useState<ScheduleView>(initialView)
  const [selectedDate, setSelectedDate] = useState(initialDate ?? toDateStr(new Date()))
  const [statusFilter, setStatusFilter] = useState<AppointmentStatus | 'todos'>('todos')
  const [panelMode, setPanelMode] = useState<PanelMode>(selectedAppointmentId ? 'detail' : null)
  const [notice, setNotice] = useState('')

  // o aviso some sozinho
  useEffect(() => {
    if (!notice) return
    // instrução para ligar à cliente fica mais tempo na tela
    const timer = setTimeout(() => setNotice(''), notice.includes('Avise') ? 30000 : 6000)
    return () => clearTimeout(timer)
  }, [notice])

  const todayStr = toDateStr(new Date())

  const { data, isLoading, isError, isFetching, refetch } = useAgenda({
    view: view === 'daily' ? 'DAILY' : 'WEEKLY',
    date: selectedDate,
    statuses: statusFilter === 'todos' ? [] : [toBackendStatus(statusFilter)],
  })

  const days: AgendaDay[] = data?.days ?? []
  const day: AgendaDay | undefined = days[0]

  const selectedAppointment =
    panelMode === 'detail' && selectedAppointmentId
      ? days.flatMap((d) => d.appointments).find((a) => a.id === selectedAppointmentId) ?? null
      : null

  const openDetail = (id: string) => {
    onSelectAppointment(id)
    setPanelMode('detail')
  }

  const closePanel = () => {
    setPanelMode(null)
    onSelectAppointment(null)
  }

  const openNewAppointment = () => {
    onSelectAppointment(null)
    setPanelMode('new-appointment')
  }

  const handleStatusChanged = (next: BackendAppointmentStatus, detail: string) => {
    if (next === 'DENIED') {
      // cancelados saem da lista ("Todos" não os mostra): fecha o painel
      closePanel()
      setNotice(detail ? `Agendamento cancelado. ${detail}` : 'Agendamento cancelado')
      return
    }
    // o atendimento pode sair da lista com o filtro atual: mostra todos
    setStatusFilter('todos')
    setNotice(next === 'CONFIRMED' ? 'Atendimento confirmado' : 'Atendimento concluído')
  }

  const shiftDate = (delta: number) => {
    const d = parseDateStr(selectedDate)
    d.setDate(d.getDate() + delta)
    setSelectedDate(toDateStr(d))
  }

  const weekStart = data?.startDate ?? selectedDate
  const panelOpen = panelMode !== null
  const dailyAppts = day?.appointments ?? []
  const daySummary = day?.summary

  return (
    <div className="flex h-full overflow-hidden">
      {/* ── Main panel ── */}
      <div className={`flex-1 flex flex-col overflow-hidden ${panelOpen ? 'hidden md:flex' : 'flex'}`}>
        {/* Toolbar */}
        <div className="px-4 md:px-6 py-3 border-b border-border bg-card shrink-0">
          <div className="flex flex-col sm:flex-row sm:items-center gap-3">
            {/* Date nav */}
            <div className="flex items-center gap-1.5">
              <button
                aria-label="Anterior"
                onClick={() => shiftDate(view === 'daily' ? -1 : -7)}
                className="size-8 rounded-lg hover:bg-muted flex items-center justify-center text-muted-foreground"
              >
                <svg className="size-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15.75 19.5L8.25 12l7.5-7.5" />
                </svg>
              </button>
              <span className="font-semibold text-foreground text-sm min-w-[200px] text-center capitalize">
                {view === 'daily'
                  ? fmtDateLong(selectedDate)
                  : `Semana de ${fmtDateShort(weekStart)}`}
              </span>
              <button
                aria-label="Próximo"
                onClick={() => shiftDate(view === 'daily' ? 1 : 7)}
                className="size-8 rounded-lg hover:bg-muted flex items-center justify-center text-muted-foreground"
              >
                <svg className="size-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8.25 4.5l7.5 7.5-7.5 7.5" />
                </svg>
              </button>
              <button
                onClick={() => setSelectedDate(todayStr)}
                className="text-xs px-3 py-1.5 bg-muted rounded-lg text-muted-foreground hover:text-foreground transition-colors"
              >
                Hoje
              </button>
            </div>

            <div className="flex items-center gap-2 sm:ml-auto">
              {/* View toggle */}
              <div className="flex bg-muted rounded-lg p-1">
                {(['daily', 'weekly'] as const).map((v) => (
                  <button
                    key={v}
                    onClick={() => setView(v)}
                    className={`px-3 py-1.5 rounded-md text-xs font-medium transition-colors ${
                      view === v
                        ? 'bg-card text-foreground shadow-sm'
                        : 'text-muted-foreground hover:text-foreground'
                    }`}
                  >
                    {v === 'daily' ? 'Diária' : 'Semanal'}
                  </button>
                ))}
              </div>

              {/* Status filter */}
              <select
                aria-label="Filtrar por status"
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value as AppointmentStatus | 'todos')}
                className="h-8 px-2 text-xs rounded-lg border border-border bg-card text-foreground focus:outline-none"
              >
                {STATUS_OPTIONS.map(({ value, label }) => (
                  <option key={value} value={value}>
                    {label}
                  </option>
                ))}
              </select>

              {/* New appointment */}
              <Button size="sm" onClick={openNewAppointment} icon={
                <svg className="size-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4.5v15m7.5-7.5h-15" />
                </svg>
              }>
                <span className="hidden sm:inline">Encaixe</span>
              </Button>
            </div>
          </div>
        </div>

        {/* Day stat strip (resumo não é afetado pelo filtro de status) */}
        {view === 'daily' && daySummary && (
          <div className="px-4 md:px-6 py-2.5 border-b border-border bg-secondary shrink-0">
            <div className="flex items-center gap-5 text-xs text-muted-foreground">
              <span>
                <strong className="text-foreground">{daySummary.total}</strong> atendimento{daySummary.total !== 1 ? 's' : ''}
              </span>
              {daySummary.confirmed > 0 && (
                <span className="text-success">
                  <strong>{daySummary.confirmed}</strong> confirmado{daySummary.confirmed !== 1 ? 's' : ''}
                </span>
              )}
              {daySummary.pendingConfirmation > 0 && (
                <span className="text-info">
                  <strong>{daySummary.pendingConfirmation}</strong> aguardando confirmação
                </span>
              )}
              {daySummary.expectedRevenue > 0 && (
                <span className="ml-auto text-success font-medium">
                  R$ {daySummary.expectedRevenue.toFixed(0)} previsto
                </span>
              )}
            </div>
          </div>
        )}

        {notice && (
          <div
            role="status"
            className="px-4 md:px-6 py-2 text-sm bg-success/10 text-success border-b border-border flex items-center justify-between gap-3 shrink-0"
          >
            <span>{notice}</span>
            <button onClick={() => setNotice('')} className="text-xs underline shrink-0">
              Fechar
            </button>
          </div>
        )}

        <div className="flex-1 overflow-y-auto p-4 md:p-6">
          {isError ? (
            <div className="flex flex-col items-center justify-center py-20 text-center">
              <div className="font-medium text-foreground mb-3">Não foi possível carregar a agenda</div>
              <Button size="sm" variant="outline" onClick={() => void refetch()}>
                Tentar novamente
              </Button>
            </div>
          ) : isLoading || !data ? (
            <div className="text-center text-sm text-muted-foreground py-20">Carregando agenda...</div>
          ) : (
            <div className={isFetching ? 'opacity-70 transition-opacity' : 'transition-opacity'}>
              {/* Daily view */}
              {view === 'daily' && (
                <>
                  {dailyAppts.length === 0 ? (
                    <div className="flex flex-col items-center justify-center py-20 text-center">
                      <div className="size-16 bg-muted rounded-full flex items-center justify-center mb-4">
                        <svg className="size-8 text-muted-foreground" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M6.75 3v2.25M17.25 3v2.25M3 18.75V7.5a2.25 2.25 0 012.25-2.25h13.5A2.25 2.25 0 0121 7.5v11.25m-18 0A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75m-18 0v-7.5A2.25 2.25 0 015.25 9h13.5A2.25 2.25 0 0121 11.25v7.5" />
                        </svg>
                      </div>
                      <div className="font-medium text-foreground mb-1">Nenhum atendimento</div>
                      <p className="text-sm text-muted-foreground">
                        {statusFilter === 'todos'
                          ? 'Não há agendamentos para este dia.'
                          : `Nenhum atendimento com status "${STATUS_OPTIONS.find((o) => o.value === statusFilter)?.label}".`}
                      </p>
                      <Button size="sm" variant="outline" className="mt-4" onClick={openNewAppointment}>
                        + Criar encaixe
                      </Button>
                    </div>
                  ) : (
                    <div className="space-y-2 max-w-2xl">
                      {dailyAppts.map((appt) => (
                        <button
                          key={appt.id}
                          onClick={() => openDetail(appt.id)}
                          className={`w-full text-left bg-card border rounded-xl p-4 hover:shadow-sm transition-all ${
                            selectedAppointmentId === appt.id && panelMode === 'detail'
                              ? 'border-primary shadow-sm'
                              : 'border-border hover:border-primary/30'
                          }`}
                        >
                          <div className="flex items-center gap-3">
                            <div className="text-center min-w-[52px] shrink-0">
                              <div className="text-base font-bold text-foreground">{fmtTime(appt.startTime)}</div>
                              <div className="text-xs text-muted-foreground mt-0.5">
                                {appt.durationMinutes == null
                                  ? ''
                                  : appt.durationMinutes < 60
                                    ? `${appt.durationMinutes}m`
                                    : `${Math.floor(appt.durationMinutes / 60)}h`}
                              </div>
                            </div>
                            <div className="w-px h-10 bg-border shrink-0" />
                            <Avatar name={appt.client?.name ?? '?'} size="sm" />
                            <div className="flex-1 min-w-0">
                              <div className="font-medium text-sm text-foreground truncate">
                                {appt.client?.name}
                              </div>
                              <div className="text-xs text-muted-foreground truncate">
                                {appt.serviceNames} · {fmtMoney(appt.totalPrice)}
                              </div>
                            </div>
                            <div className="flex items-center gap-2 shrink-0">
                              <StatusBadge status={toFrontStatus(appt.status)} />
                              {appt.generalObservation && (
                                <span title="Tem observações" className="text-muted-foreground">
                                  <svg className="size-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M7.5 8.25h9m-9 3H12m-9.75 1.51c0 1.6 1.123 2.994 2.707 3.227 1.129.166 2.27.293 3.423.379.35.026.67.21.865.501L12 21l2.755-4.133a1.14 1.14 0 01.865-.501 48.172 48.172 0 003.423-.379c1.584-.233 2.707-1.626 2.707-3.228V6.741c0-1.602-1.123-2.995-2.707-3.228A48.394 48.394 0 0012 3c-2.392 0-4.744.175-7.043.513C3.373 3.746 2.25 5.14 2.25 6.741v6.018z" />
                                  </svg>
                                </span>
                              )}
                            </div>
                          </div>
                        </button>
                      ))}
                    </div>
                  )}
                </>
              )}

              {/* Weekly view */}
              {view === 'weekly' && (
                <div className="overflow-x-auto">
                  <div className="min-w-[600px]">
                    <div className="grid grid-cols-7 gap-2 mb-3">
                      {days.map(({ date, summary }) => {
                        const d = parseDateStr(date)
                        const isToday = date === todayStr
                        return (
                          <button
                            key={date}
                            onClick={() => { setSelectedDate(date); setView('daily') }}
                            className={`text-center p-2 rounded-lg transition-colors ${
                              isToday
                                ? 'bg-primary text-primary-foreground'
                                : 'hover:bg-muted text-foreground'
                            }`}
                          >
                            <div className="text-xs font-medium">{DAY_NAMES_SHORT[d.getDay()]}</div>
                            <div className="text-lg font-bold">{d.getDate()}</div>
                            {summary.total > 0 && (
                              <div className={`text-xs mt-0.5 font-medium ${isToday ? 'text-primary-foreground/80' : 'text-muted-foreground'}`}>
                                {summary.total}
                              </div>
                            )}
                          </button>
                        )
                      })}
                    </div>

                    <div className="grid grid-cols-7 gap-2">
                      {days.map(({ date, appointments: dayAppts }) => {
                        const isToday = date === todayStr
                        return (
                          <div
                            key={date}
                            className={`min-h-[180px] rounded-xl border p-2 ${
                              isToday ? 'border-primary/30 bg-primary/5' : 'border-border bg-card'
                            }`}
                          >
                            {dayAppts.length === 0 ? (
                              <div className="text-xs text-muted-foreground text-center pt-6 opacity-40">—</div>
                            ) : (
                              <div className="space-y-1.5">
                                {dayAppts.map((appt) => (
                                  <button
                                    key={appt.id}
                                    onClick={() => { setSelectedDate(date); openDetail(appt.id); setView('daily') }}
                                    className="w-full text-left"
                                  >
                                    <div className={`text-xs p-1.5 rounded-md leading-tight ${WEEK_CARD_COLORS[appt.status]}`}>
                                      <div className="font-semibold">{fmtTime(appt.startTime)}</div>
                                      <div className="truncate">{(appt.client?.name ?? '').split(' ')[0]}</div>
                                    </div>
                                  </button>
                                ))}
                              </div>
                            )}
                          </div>
                        )
                      })}
                    </div>
                  </div>
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {/* ── Right panel ── */}
      {panelOpen && (
        <div className="w-full md:w-80 bg-card border-l border-border flex flex-col shrink-0 overflow-hidden">
          {panelMode === 'new-appointment' && (
            <NewAppointmentPanel
              professional={professional}
              services={services ?? []}
              defaultDate={selectedDate}
              onCreated={(created) => {
                // mostra o novo agendamento: dia dele, sem filtro de status
                setStatusFilter('todos')
                setSelectedDate(created.items[0].startDateTime.slice(0, 10))
                openDetail(created.id)
              }}
              onClose={closePanel}
            />
          )}
          {panelMode === 'detail' && selectedAppointment && (
            <DetailPanel
              key={selectedAppointment.id}
              appointment={selectedAppointment}
              onClose={closePanel}
              onStatusChanged={handleStatusChanged}
              onRescheduled={(newDate, clientHasEmail) => {
                // o agendamento muda de dia e passa a "reagendado": acompanha-o na tela
                setStatusFilter('todos')
                setSelectedDate(newDate)
                setNotice(
                  clientHasEmail
                    ? 'Agendamento reagendado. A cliente será avisada por e-mail.'
                    : 'Agendamento reagendado. Avise a cliente por telefone ou WhatsApp.',
                )
              }}
            />
          )}
          {panelMode === 'detail' && !selectedAppointment && (
            <div className="p-4 text-sm text-muted-foreground">
              {isFetching ? (
                'Carregando atendimento...'
              ) : (
                <>
                  <p className="mb-3">Atendimento não encontrado nesta visão (filtro ou período).</p>
                  <Button size="sm" variant="outline" onClick={closePanel}>
                    Fechar
                  </Button>
                </>
              )}
            </div>
          )}
        </div>
      )}
    </div>
  )
}
