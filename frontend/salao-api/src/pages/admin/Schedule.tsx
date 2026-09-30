import { useState } from 'react'
import type { AppointmentStatus } from '../../types'
import { StatusBadge, Button, Avatar, Input, Textarea } from '../../components/ui'
import { TIME_SLOTS, UNAVAILABLE_SLOTS } from '../../data'
import { Service } from '@/interfaces/Service'
import { Appointment } from '@/interfaces/Appointment'

interface ScheduleProps {
  appointments: Appointment[]
  services: Service[] | undefined
  onUpdateAppointment: (id: string, updates: Partial<Appointment>) => void
  onAddAppointment: (appointment: Appointment) => void
  selectedAppointmentId: string | null
  onSelectAppointment: (id: string | null) => void
}

type ScheduleView = 'daily' | 'weekly'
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

// ─── New Appointment Form ────────────────────────────────────────────────────

interface NewApptFormData {
  clientName: string
  clientPhone: string
  clientEmail: string
  serviceId: string
  date: string
  time: string
  notes: string
}

const EMPTY_FORM: NewApptFormData = {
  clientName: '',
  clientPhone: '',
  clientEmail: '',
  serviceId: '',
  date: '',
  time: '',
  notes: '',
}

interface NewAppointmentPanelProps {
  services: Service[]
  appointments: Appointment[]
  defaultDate: string
  onAdd: (appt: Appointment) => void
  onClose: () => void
}

function NewAppointmentPanel({
  services,
  appointments,
  defaultDate,
  onAdd,
  onClose,
}: NewAppointmentPanelProps) {
  const [form, setForm] = useState<NewApptFormData>({ ...EMPTY_FORM, date: defaultDate })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [saving, setSaving] = useState(false)

  const getAvailableSlots = (dateStr: string) => {
    const taken = new Set([
      ...appointments
        .filter((a) => a.date === dateStr && a.status !== 'cancelado')
        .map((a) => a.time),
      ...(UNAVAILABLE_SLOTS[dateStr] || []),
    ])
    return TIME_SLOTS.map((t) => ({ time: t, available: !taken.has(t) }))
  }

  const handlePhoneChange = (value: string) => {
    const digits = value.replace(/\D/g, '').slice(0, 11)
    let formatted = digits
    if (digits.length >= 2) formatted = `(${digits.slice(0, 2)}) ${digits.slice(2)}`
    if (digits.length >= 7)
      formatted = `(${digits.slice(0, 2)}) ${digits.slice(2, 7)}-${digits.slice(7)}`
    setForm((p) => ({ ...p, clientPhone: formatted }))
    if (errors.clientPhone) setErrors((p) => ({ ...p, clientPhone: '' }))
  }

  const validate = () => {
    const errs: Record<string, string> = {}
    if (!form.clientName.trim()) errs.clientName = 'Nome é obrigatório'
    if (!form.clientPhone.trim()) errs.clientPhone = 'Telefone é obrigatório'
    else if (form.clientPhone.replace(/\D/g, '').length < 10)
      errs.clientPhone = 'Telefone inválido'
    if (!form.serviceId) errs.serviceId = 'Selecione um serviço'
    if (!form.date) errs.date = 'Selecione uma data'
    if (!form.time) errs.time = 'Selecione um horário'
    setErrors(errs)
    return Object.keys(errs).length === 0
  }

  const handleSubmit = async () => {
    if (!validate()) return
    setSaving(true)
    await new Promise((r) => setTimeout(r, 600))
    const service = services.find((s) => s.id === form.serviceId)!
    onAdd({
      id: `a${Date.now()}`,
      client: {
        name: form.clientName,
        cellphoneNumber: form.clientPhone,
        email: form.clientEmail,
      }, 
      service,
      date: form.date,
      time: form.time,
      status: 'confirmado',
      observations: form.notes,
    })
    setSaving(false)
    onClose()
  }

  const slots = form.date ? getAvailableSlots(form.date) : []
  const availableSlots = slots.filter((s) => s.available)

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
          <div className="text-xs font-semibold text-muted-foreground uppercase tracking-wider mb-3">
            Serviço
          </div>
          <div className="space-y-1.5">
            {services.map((s) => (
              <button
                key={s.id}
                onClick={() => {
                  setForm((p) => ({ ...p, serviceId: s.id }))
                  if (errors.serviceId) setErrors((p) => ({ ...p, serviceId: '' }))
                }}
                className={`w-full text-left px-3 py-2.5 rounded-lg border text-sm transition-all ${
                  form.serviceId === s.id
                    ? 'border-primary bg-primary/5'
                    : 'border-border bg-card hover:border-primary/40'
                }`}
              >
                <div className="flex items-center justify-between">
                  <div>
                    <span className="font-medium text-foreground">{s.name}</span>
                    <span className="text-muted-foreground text-xs ml-2">{fmtDuration(s.duration)}</span>
                  </div>
                  <span className="text-sm font-semibold text-foreground shrink-0">
                    R$ {s.price.toFixed(0)}
                  </span>
                </div>
              </button>
            ))}
            {errors.serviceId && (
              <p className="text-xs text-destructive">{errors.serviceId}</p>
            )}
          </div>
        </div>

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
                {availableSlots.length === 0 ? (
                  <div className="p-3 bg-destructive/10 border border-destructive/20 rounded-lg text-xs text-destructive text-center">
                    Sem horários disponíveis neste dia. Escolha outra data.
                  </div>
                ) : (
                  <div className="grid grid-cols-3 gap-1.5">
                    {slots.map(({ time, available }) => (
                      <button
                        key={time}
                        disabled={!available}
                        onClick={() => {
                          setForm((p) => ({ ...p, time }))
                          if (errors.time) setErrors((p) => ({ ...p, time: '' }))
                        }}
                        className={`py-2 rounded-lg text-xs font-medium transition-all ${
                          form.time === time
                            ? 'bg-primary text-primary-foreground'
                            : available
                              ? 'bg-card border border-border hover:border-primary text-foreground'
                              : 'bg-muted text-muted-foreground/40 cursor-not-allowed line-through'
                        }`}
                      >
                        {time}
                      </button>
                    ))}
                  </div>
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
        <Button size="sm" className="w-full" loading={saving} onClick={handleSubmit}>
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
  appointment: Appointment
  services: Service[]
  appointments: Appointment[]
  onUpdate: (id: string, updates: Partial<Appointment>) => void
  onClose: () => void
}

function DetailPanel({ appointment, services, appointments, onUpdate, onClose }: DetailPanelProps) {
  const [rescheduleMode, setRescheduleMode] = useState(false)
  const [newDate, setNewDate] = useState('')
  const [newTime, setNewTime] = useState('')
  const [editMode, setEditMode] = useState(false)
  const [editNotes, setEditNotes] = useState(appointment.observations || '')

  const getAvailableSlots = (dateStr: string) => {
    const taken = new Set([
      ...appointments
        .filter((a) => a.date === dateStr && a.status !== 'cancelado' && a.id !== appointment.id)
        .map((a) => a.time),
      ...(UNAVAILABLE_SLOTS[dateStr] || []),
    ])
    return TIME_SLOTS.map((t) => ({ time: t, available: !taken.has(t) }))
  }

  const handleReschedule = () => {
    if (!newDate || !newTime) return
    onUpdate(appointment.id!, { date: newDate, time: newTime, status: 'reagendado' })
    setRescheduleMode(false)
    setNewDate('')
    setNewTime('')
  }

  const handleSaveNotes = () => {
    onUpdate(appointment.id, { observations: editNotes || undefined })
    setEditMode(false)
  }

  const slots = newDate ? getAvailableSlots(newDate) : []

  return (
    <div className="flex flex-col h-full">
      <div className="flex items-center justify-between px-4 py-4 border-b border-border shrink-0">
        <div>
          <h3 className="font-semibold text-foreground">Detalhes</h3>
          <p className="text-xs text-muted-foreground mt-0.5">Atendimento #{appointment.id}</p>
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
        {/* Client */}
        <div className="flex items-center gap-3 p-3 bg-secondary rounded-xl">
          <Avatar name={appointment.client.name} size="lg" />
          <div className="min-w-0">
            <div className="font-semibold text-foreground truncate">{appointment.client.name}</div>
            <div className="text-sm text-muted-foreground">{appointment.client.cellphoneNumber}</div>
            {appointment.client.email && (
              <div className="text-xs text-muted-foreground truncate">{appointment.client.email}</div>
            )}
          </div>
        </div>

        {/* Info */}
        <div className="space-y-2.5 text-sm">
          {[
            { label: 'Serviço', value: appointment.service.name },
            { label: 'Data', value: fmtDateLong(appointment.date) },
            { label: 'Horário', value: appointment.time },
            { label: 'Duração', value: fmtDuration(appointment.service.duration) },
            {
              label: 'Valor',
              value: `R$ ${appointment.service.price.toFixed(2).replace('.', ',')}`,
            },
          ].map(({ label, value }) => (
            <div key={label} className="flex justify-between">
              <span className="text-muted-foreground">{label}</span>
              <span className="font-medium text-foreground text-right capitalize">{value}</span>
            </div>
          ))}
          <div className="flex justify-between items-center pt-1 border-t border-border">
            <span className="text-muted-foreground">Status</span>
            <StatusBadge status={appointment.status} />
          </div>
        </div>

        {/* Notes */}
        <div className="border border-border rounded-xl p-3 space-y-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-muted-foreground uppercase tracking-wider">
              Observações
            </span>
            <button
              onClick={() => {
                setEditMode(!editMode)
                setEditNotes(appointment.observations || '')
              }}
              className="text-xs text-primary hover:underline"
            >
              {editMode ? 'Cancelar' : 'Editar'}
            </button>
          </div>
          {editMode ? (
            <div className="space-y-2">
              <textarea
                value={editNotes}
                onChange={(e) => setEditNotes(e.target.value)}
                rows={3}
                placeholder="Adicione observações sobre este atendimento..."
                className="w-full px-3 py-2 text-sm rounded-lg border border-border bg-card placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-primary/40 resize-none"
              />
              <Button size="sm" onClick={handleSaveNotes}>
                Salvar
              </Button>
            </div>
          ) : (
            <p className="text-sm text-foreground">
              {appointment.observations || (
                <span className="text-muted-foreground italic">Sem observações</span>
              )}
            </p>
          )}
        </div>

        {/* Reschedule form */}
        {rescheduleMode && (
          <div className="border border-border rounded-xl p-4 space-y-3 bg-muted">
            <div className="font-medium text-sm text-foreground">Reagendar para:</div>
            <div className="space-y-1">
              <label className="text-xs text-muted-foreground">Nova data</label>
              <input
                type="date"
                value={newDate}
                min={toDateStr(new Date())}
                onChange={(e) => {
                  setNewDate(e.target.value)
                  setNewTime('')
                }}
                className="w-full h-9 px-3 text-sm rounded-lg border border-border bg-card focus:outline-none focus:ring-2 focus:ring-primary/40"
              />
            </div>
            {newDate && (
              <div className="space-y-1">
                <label className="text-xs text-muted-foreground">Novo horário</label>
                <div className="grid grid-cols-3 gap-1.5">
                  {slots.map(({ time, available }) => (
                    <button
                      key={time}
                      disabled={!available}
                      onClick={() => setNewTime(time)}
                      className={`py-1.5 rounded-md text-xs font-medium transition-all ${
                        newTime === time
                          ? 'bg-primary text-primary-foreground'
                          : available
                            ? 'bg-card border border-border hover:border-primary text-foreground'
                            : 'bg-muted/60 text-muted-foreground/40 cursor-not-allowed line-through'
                      }`}
                    >
                      {time}
                    </button>
                  ))}
                </div>
              </div>
            )}
            <div className="flex gap-2 pt-1">
              <Button
                size="sm"
                className="flex-1"
                onClick={handleReschedule}
                disabled={!newDate || !newTime}
              >
                Confirmar
              </Button>
              <Button size="sm" variant="outline" onClick={() => setRescheduleMode(false)}>
                Cancelar
              </Button>
            </div>
          </div>
        )}
      </div>

      {/* Actions */}
      {!rescheduleMode && appointment.status !== 'cancelado' && appointment.status !== 'concluido' && (
        <div className="p-4 border-t border-border shrink-0 space-y-2">
          {appointment.status === 'agendado' && (
            <Button
              size="sm"
              className="w-full"
              onClick={() => onUpdate(appointment.id, { status: 'confirmado' })}
            >
              Confirmar Atendimento
            </Button>
          )}
          {(appointment.status === 'confirmado' || appointment.status === 'reagendado') && (
            <Button
              size="sm"
              className="w-full bg-success text-success-foreground hover:opacity-90"
              onClick={() => onUpdate(appointment.id, { status: 'concluido' })}
            >
              Marcar como Concluído
            </Button>
          )}
          <Button
            size="sm"
            variant="outline"
            className="w-full"
            onClick={() => {
              setRescheduleMode(true)
              setEditMode(false)
            }}
          >
            Reagendar
          </Button>
          <Button
            size="sm"
            variant="danger"
            className="w-full"
            onClick={() => {
              if (window.confirm('Confirma o cancelamento deste agendamento?')) {
                onUpdate(appointment.id, { status: 'cancelado' })
                onClose()
              }
            }}
          >
            Cancelar Agendamento
          </Button>
        </div>
      )}
      {appointment.status === 'concluido' && (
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
  appointments,
  services,
  onUpdateAppointment,
  onAddAppointment,
  selectedAppointmentId,
  onSelectAppointment,
}: ScheduleProps) {
  const [view, setView] = useState<ScheduleView>('daily')
  const [selectedDate, setSelectedDate] = useState(toDateStr(new Date()))
  const [statusFilter, setStatusFilter] = useState<AppointmentStatus | 'todos'>('todos')
  const [panelMode, setPanelMode] = useState<PanelMode>(selectedAppointmentId ? 'detail' : null)

  const todayStr = toDateStr(new Date())

  const selectedAppointment =
    panelMode === 'detail' && selectedAppointmentId
      ? appointments.find((a) => a.id === selectedAppointmentId) ?? null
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

  const shiftDate = (delta: number) => {
    const d = parseDateStr(selectedDate)
    d.setDate(d.getDate() + delta)
    setSelectedDate(toDateStr(d))
  }

  const getWeekDates = () => {
    const d = parseDateStr(selectedDate)
    const dow = d.getDay()
    const monday = new Date(d)
    monday.setDate(d.getDate() - (dow === 0 ? 6 : dow - 1))
    return Array.from({ length: 7 }, (_, i) => {
      const curr = new Date(monday)
      curr.setDate(monday.getDate() + i)
      return toDateStr(curr)
    })
  }

  const dailyAppts = appointments
    .filter(
      (a) => a.date === selectedDate && (statusFilter === 'todos' || a.status === statusFilter)
    )
    .sort((a, b) => a.time.localeCompare(b.time))

  const panelOpen = panelMode !== null
  const weekDates = getWeekDates()

  // stat strip for the selected day
  const daySummary = {
    total: appointments.filter((a) => a.date === selectedDate && a.status !== 'cancelado').length,
    confirmados: appointments.filter(
      (a) => a.date === selectedDate && a.status === 'confirmado'
    ).length,
    agendados: appointments.filter(
      (a) => a.date === selectedDate && a.status === 'agendado'
    ).length,
    revenue: appointments
      .filter(
        (a) =>
          a.date === selectedDate &&
          (a.status === 'confirmado' || a.status === 'concluido')
      )
      .reduce((s, a) => s + a.service.price, 0),
  }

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
                  : `Semana de ${fmtDateShort(weekDates[0])}`}
              </span>
              <button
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
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value as AppointmentStatus | 'todos')}
                className="h-8 px-2 text-xs rounded-lg border border-border bg-card text-foreground focus:outline-none"
              >
                <option value="todos">Todos</option>
                <option value="agendado">Agendado</option>
                <option value="confirmado">Confirmado</option>
                <option value="concluido">Concluído</option>
                <option value="cancelado">Cancelado</option>
                <option value="reagendado">Reagendado</option>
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

        {/* Day stat strip */}
        {view === 'daily' && (
          <div className="px-4 md:px-6 py-2.5 border-b border-border bg-secondary shrink-0">
            <div className="flex items-center gap-5 text-xs text-muted-foreground">
              <span>
                <strong className="text-foreground">{daySummary.total}</strong> atendimento{daySummary.total !== 1 ? 's' : ''}
              </span>
              {daySummary.confirmados > 0 && (
                <span className="text-success">
                  <strong>{daySummary.confirmados}</strong> confirmado{daySummary.confirmados !== 1 ? 's' : ''}
                </span>
              )}
              {daySummary.agendados > 0 && (
                <span className="text-info">
                  <strong>{daySummary.agendados}</strong> aguardando confirmação
                </span>
              )}
              {daySummary.revenue > 0 && (
                <span className="ml-auto text-success font-medium">
                  R$ {daySummary.revenue.toFixed(0)} previsto
                </span>
              )}
            </div>
          </div>
        )}

        <div className="flex-1 overflow-y-auto p-4 md:p-6">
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
                  <p className="text-sm text-muted-foreground mb-4">
                    {statusFilter === 'todos'
                      ? 'Não há agendamentos para este dia.'
                      : `Nenhum atendimento com status "${statusFilter}".`}
                  </p>
                  <Button size="sm" variant="outline" onClick={openNewAppointment}>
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
                          <div className="text-base font-bold text-foreground">{appt.time}</div>
                          <div className="text-xs text-muted-foreground mt-0.5">
                            {appt.service.duration < 60
                              ? `${appt.service.duration}m`
                              : `${Math.floor(appt.service.duration / 60)}h`}
                          </div>
                        </div>
                        <div className="w-px h-10 bg-border shrink-0" />
                        <Avatar name={appt.client.name} size="sm" />
                        <div className="flex-1 min-w-0">
                          <div className="font-medium text-sm text-foreground truncate">
                            {appt.client.name}
                          </div>
                          <div className="text-xs text-muted-foreground truncate">
                            {appt.service.name} · R$ {appt.service.price.toFixed(0)}
                          </div>
                        </div>
                        <div className="flex items-center gap-2 shrink-0">
                          <StatusBadge status={appt.status} />
                          {appt.observations && (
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
                  {weekDates.map((date) => {
                    const d = parseDateStr(date)
                    const isToday = date === todayStr
                    const count = appointments.filter(
                      (a) => a.date === date && a.status !== 'cancelado'
                    ).length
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
                        {count > 0 && (
                          <div className={`text-xs mt-0.5 font-medium ${isToday ? 'text-primary-foreground/80' : 'text-muted-foreground'}`}>
                            {count}
                          </div>
                        )}
                      </button>
                    )
                  })}
                </div>

                <div className="grid grid-cols-7 gap-2">
                  {weekDates.map((date) => {
                    const dayAppts = appointments
                      .filter((a) => a.date === date && a.status !== 'cancelado')
                      .sort((a, b) => a.time.localeCompare(b.time))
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
                                <div
                                  className={`text-xs p-1.5 rounded-md leading-tight ${
                                    appt.status === 'agendado'
                                      ? 'bg-info/10 text-info'
                                      : appt.status === 'confirmado'
                                        ? 'bg-success/10 text-success'
                                        : appt.status === 'concluido'
                                          ? 'bg-muted text-muted-foreground'
                                          : appt.status === 'reagendado'
                                            ? 'bg-warning/15 text-warning-foreground'
                                            : 'bg-destructive/10 text-destructive'
                                  }`}
                                >
                                  <div className="font-semibold">{appt.time}</div>
                                  <div className="truncate">{appt.client.name.split(' ')[0]}</div>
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
      </div>

      {/* ── Right panel ── */}
      {panelOpen && (
        <div className="w-full md:w-80 bg-card border-l border-border flex flex-col shrink-0 overflow-hidden">
          {panelMode === 'new-appointment' && (
            <NewAppointmentPanel
              services={services ?? []}
              appointments={appointments}
              defaultDate={selectedDate}
              onAdd={(appt) => {
                onAddAppointment(appt)
                setSelectedDate(appt.date)
                openDetail(appt.id)
              }}
              onClose={closePanel}
            />
          )}
          {panelMode === 'detail' && selectedAppointment && (
            <DetailPanel
              appointment={selectedAppointment}
              services={services?? []}
              appointments={appointments}
              onUpdate={onUpdateAppointment}
              onClose={closePanel}
            />
          )}
        </div>
      )}
    </div>
  )
}
