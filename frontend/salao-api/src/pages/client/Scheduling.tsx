import { useAppointmentMutate } from '@/hooks/useAppointmentMutate'
import { useAvailability } from '@/hooks/useAvailability'
import type { AppointmentCreated, AppointmentCreateRequest } from '@/interfaces/Appointment'
import { Service } from '@/interfaces/Service'
import { useEffect, useState } from 'react'
import { Button, Card, Input, StatusBadge, Textarea } from '../../components/ui'
import { getApiErrorMessage } from '@/utils/apiError'
import { formatPhone, onlyDigits } from '@/utils/phone'
import { MAX_SERVICES, buildSchedule, buildSequentialItems, summarizeSelection } from '@/utils/sequentialItems'

interface BookingProps {
  services: Service[] | undefined
  initialService: Service | null
  onComplete: (appointment: AppointmentCreated) => void
  onBack: () => void
  onHome: () => void
}

type Step = 'service' | 'datetime' | 'contact' | 'success'

const STEPS = [
  { id: 'service' as Step, label: 'Serviço' },
  { id: 'datetime' as Step, label: 'Data & Hora' },
  { id: 'contact' as Step, label: 'Seus dados' },
]

const MONTH_NAMES = [
  'Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho',
  'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro',
]
const DAY_NAMES = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb']
const DAY_NAMES_LONG = [
  'domingo', 'segunda-feira', 'terça-feira', 'quarta-feira',
  'quinta-feira', 'sexta-feira', 'sábado',
]

function fmtDuration(min: number) {
  if (min < 60) return `${min} min`
  return `${Math.floor(min / 60)}h${min % 60 ? `${min % 60}min` : ''}`
}

function fmtDateDisplay(dateStr: string) {
  const [y, m, d] = dateStr.split('-').map(Number)
  const date = new Date(y, m - 1, d)
  return `${DAY_NAMES_LONG[date.getDay()]}, ${d} de ${MONTH_NAMES[m - 1]}`
}

function fmtPrice(value: number) {
  return `R$ ${value.toFixed(2).replace('.', ',')}`
}

function toDateStr(y: number, m: number, d: number) {
  return `${y}-${String(m + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`
}

export default function Scheduling({
  services,
  initialService,
  onComplete,
  onBack,
  onHome,
}: BookingProps) {
  const [step, setStep] = useState<Step>(initialService ? 'datetime' : 'service')
  // serviços na ordem escolhida; são feitos em sequência a partir de um único horário
  const [selectedServices, setSelectedServices] = useState<Service[]>(initialService ? [initialService] : [])
  const [selectedDate, setSelectedDate] = useState('')
  const [selectedTime, setSelectedTime] = useState('')
  const [currentMonth, setCurrentMonth] = useState(() => {
    const d = new Date()
    return { year: d.getFullYear(), month: d.getMonth() }
  })
  const [formData, setFormData] = useState({ name: '', phone: '', email: '', notes: '' })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [submitting, setSubmitting] = useState(false)
  const [confirmedAppointment, setConfirmedAppointment] = useState<AppointmentCreated | null>(null)
  const [submitError, setSubmitError] = useState('')

  const { mutateAsync } = useAppointmentMutate()

  const {
    data: availability,
    isLoading: isLoadingAvailability,
    isError: isAvailabilityError,
    refetch: refetchAvailability,
  } = useAvailability(
    selectedServices.map((s) => s.id),
    selectedDate
  )

  useEffect(() => {
    if (initialService) {
      setSelectedServices([initialService])
      setStep('datetime')
    }
  }, [initialService])

  const summary = summarizeSelection(selectedServices)
  const schedule = selectedTime ? buildSchedule(selectedServices, selectedTime) : []

  // mudou a lista: o horário escolhido deixa de valer (a duração total mudou)
  const changeServices = (next: Service[]) => {
    setSelectedServices(next)
    setSelectedTime('')
    setSubmitError('')
  }

  const toggleService = (service: Service) => {
    if (selectedServices.some((s) => s.id === service.id)) {
      changeServices(selectedServices.filter((s) => s.id !== service.id))
    } else if (selectedServices.length < MAX_SERVICES) {
      changeServices([...selectedServices, service])
    }
  }

  const today = new Date()
  today.setHours(0, 0, 0, 0)

  const stepIndex = STEPS.findIndex((s) => s.id === step)

  const isDateDisabled = (y: number, m: number, d: number) => {
    const date = new Date(y, m, d)
    if (date < today) return true
    return date.getDay() === 0
  }

  const validateForm = () => {
    const errs: Record<string, string> = {}
    if (!formData.name.trim()) errs.name = 'Nome é obrigatório'
    if (!formData.phone.trim()) errs.phone = 'Telefone é obrigatório'
    else if (formData.phone.replace(/\D/g, '').length < 10) errs.phone = 'Telefone inválido'
    if (formData.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(formData.email))
      errs.email = 'E-mail inválido'
    setErrors(errs)
    return Object.keys(errs).length === 0
  }

  const handlePhoneChange = (value: string) => {
    setFormData((p) => ({ ...p, phone: formatPhone(value) }))
    if (errors.phone) setErrors((p) => ({ ...p, phone: '' }))
  }

  const handleSubmit = async () => {
    if (!validateForm() || selectedServices.length === 0) return
    setSubmitting(true)
    setSubmitError('')

    const appointment: AppointmentCreateRequest = {
      client: {
        name: formData.name.trim(),
        cellphoneNumber: onlyDigits(formData.phone),
        email: formData.email.trim(),
      },
      observations: formData.notes || undefined,
      // sem professionalId: o backend escolhe o primeiro profissional livre
      // cada serviço começa quando o anterior termina
      items: buildSequentialItems(selectedServices, selectedDate, selectedTime),
    }

    try {
      const createdAppointment = await mutateAsync(appointment)
      setConfirmedAppointment(createdAppointment)
      setStep('success')
      onComplete(createdAppointment)
    } catch (error) {
      // o horário pode ter sido tomado por outra cliente: volta para a escolha de horário
      setSubmitError(getApiErrorMessage(error, 'Não foi possível concluir o agendamento. Tente novamente.'))
      setSelectedTime('')
      setStep('datetime')
      void refetchAvailability()
    } finally {
      setSubmitting(false)
    }
  }

  const resetForm = () => {
    setStep('service')
    setSelectedServices([])
    setSelectedDate('')
    setSelectedTime('')
    setFormData({ name: '', phone: '', email: '', notes: '' })
    setErrors({})
    setConfirmedAppointment(null)
    setSubmitError('')
  }

  const goBack = () => {
    const prev: Partial<Record<Step, Step>> = {
      datetime: 'service',
      contact: 'datetime',
    }
    if (prev[step]) setStep(prev[step]!)
    else onBack()
  }

  const daysInMonth = (y: number, m: number) => new Date(y, m + 1, 0).getDate()
  const firstDayOfMonth = (y: number, m: number) => new Date(y, m, 1).getDay()

  return (
    <div className="max-w-3xl mx-auto px-4 py-10">
      {/* Back button */}
      {step !== "success" && (
        <button
          onClick={goBack}
          className="flex items-center gap-1.5 text-sm text-muted-foreground hover:text-foreground transition-colors mb-5"
        >
          <svg
            className="size-4"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              strokeWidth={2}
              d="M10.5 19.5L3 12m0 0l7.5-7.5M3 12h18"
            />
          </svg>
          {step === "service" ? "Voltar para serviços" : "Voltar"}
        </button>
      )}

      <h1
        className="text-2xl font-semibold text-foreground mb-6"
        style={{ fontFamily: "var(--font-display)" }}
      >
        Agendamento
      </h1>

      {/* Step indicator */}
      {step !== "success" && (
        <div className="flex items-center gap-0 mb-8">
          {STEPS.map((s, i) => {
            const done = i < stepIndex;
            const active = i === stepIndex;
            return (
              <div key={s.id} className="flex items-center">
                <div className="flex items-center gap-2">
                  <div
                    className={`size-7 rounded-full flex items-center justify-center text-xs font-semibold shrink-0 transition-all ${
                      done
                        ? "bg-success text-success-foreground"
                        : active
                          ? "bg-primary text-primary-foreground"
                          : "bg-muted text-muted-foreground"
                    }`}
                  >
                    {done ? (
                      <svg
                        className="size-4"
                        fill="none"
                        stroke="currentColor"
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          strokeWidth={2.5}
                          d="M5 13l4 4L19 7"
                        />
                      </svg>
                    ) : (
                      i + 1
                    )}
                  </div>
                  <span
                    className={`text-sm font-medium hidden sm:block ${active ? "text-foreground" : "text-muted-foreground"}`}
                  >
                    {s.label}
                  </span>
                </div>
                {i < STEPS.length - 1 && (
                  <div
                    className={`h-px w-8 md:w-14 mx-2 transition-colors ${done ? "bg-success" : "bg-border"}`}
                  />
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* ── Step: Service ── */}
      {step === "service" && (
        <div className="space-y-3">
          <p className="text-muted-foreground mb-5">
            Selecione os serviços que deseja agendar. Você pode escolher mais de
            um; eles serão feitos em sequência.
          </p>
          {services?.map((service) => {
            const selected = selectedServices.some((s) => s.id === service.id);
            const limitReached = !selected && selectedServices.length >= MAX_SERVICES;
            return (
              <button
                key={service.id}
                type="button"
                aria-pressed={selected}
                disabled={limitReached}
                onClick={() => toggleService(service)}
                className={`w-full text-left p-5 bg-card border rounded-xl transition-all group disabled:opacity-50 ${
                  selected
                    ? "border-primary ring-1 ring-primary shadow-sm"
                    : "border-border hover:border-primary hover:shadow-sm"
                }`}
              >
                <div className="flex items-start justify-between gap-4">
                  <span
                    aria-hidden="true"
                    className={`mt-0.5 size-5 shrink-0 rounded-md border flex items-center justify-center ${
                      selected
                        ? "bg-primary border-primary text-primary-foreground"
                        : "border-border bg-card"
                    }`}
                  >
                    {selected && (
                      <svg className="size-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={3} d="M5 13l4 4L19 7" />
                      </svg>
                    )}
                  </span>
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2 mb-1 flex-wrap">
                      <span className="font-semibold text-foreground group-hover:text-primary transition-colors">
                        {service.name}
                      </span>
                      {service.popular && (
                        <span className="text-xs bg-primary/10 text-primary px-2 py-0.5 rounded-full">
                          Popular
                        </span>
                      )}
                    </div>
                    <p className="text-sm text-muted-foreground line-clamp-1 mb-2">
                      {service.description}
                    </p>
                    <div className="flex items-center gap-4 text-xs text-muted-foreground">
                      <span className="flex items-center gap-1">
                        <svg className="size-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                          <path
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            strokeWidth={2}
                            d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z"
                          />
                        </svg>
                        {fmtDuration(service.duration)}
                      </span>
                      <span>{service.category}</span>
                    </div>
                  </div>
                  <div className="text-right shrink-0">
                    <div className="text-lg font-semibold text-foreground">
                      {fmtPrice(service.price)}
                    </div>
                  </div>
                </div>
              </button>
            );
          })}

          {/* Resumo da seleção + avançar */}
          <div className="sticky bottom-0 -mx-4 px-4 py-4 bg-background/95 backdrop-blur border-t border-border flex items-center justify-between gap-4">
            <div className="text-sm" aria-live="polite">
              {summary.count === 0 ? (
                <span className="text-muted-foreground">Nenhum serviço selecionado</span>
              ) : (
                <>
                  <div className="font-medium text-foreground">
                    {summary.count} {summary.count === 1 ? "serviço" : "serviços"} ·{" "}
                    {fmtDuration(summary.totalDuration)} · {fmtPrice(summary.totalPrice)}
                  </div>
                  {summary.count >= MAX_SERVICES && (
                    <div className="text-xs text-muted-foreground">
                      Máximo de {MAX_SERVICES} serviços por agendamento
                    </div>
                  )}
                </>
              )}
            </div>
            <Button disabled={summary.count === 0} onClick={() => setStep("datetime")}>
              Continuar
            </Button>
          </div>
        </div>
      )}

      {/* ── Step: Date & Time ── */}
      {step === "datetime" && selectedServices.length > 0 && (
        <div className="space-y-6">
          {/* Selected services summary */}
          <div className="p-4 bg-secondary border border-border rounded-xl space-y-3">
            <ul className="space-y-2">
              {selectedServices.map((service, i) => (
                <li key={service.id} className="flex items-center justify-between gap-3">
                  <div className="min-w-0">
                    <div className="font-semibold text-foreground">{service.name}</div>
                    <div className="text-sm text-muted-foreground">
                      {fmtDuration(service.duration)} · {fmtPrice(service.price)}
                      {schedule[i] && ` · ${schedule[i].start}–${schedule[i].end}`}
                    </div>
                  </div>
                  {selectedServices.length > 1 && (
                    <button
                      type="button"
                      aria-label={`Remover ${service.name}`}
                      onClick={() => toggleService(service)}
                      className="text-xs text-muted-foreground hover:text-destructive hover:underline shrink-0"
                    >
                      Remover
                    </button>
                  )}
                </li>
              ))}
            </ul>
            {selectedServices.length > 1 && (
              <div className="flex items-center justify-between border-t border-border pt-2 text-sm font-medium text-foreground">
                <span>Total</span>
                <span>
                  {fmtDuration(summary.totalDuration)} · {fmtPrice(summary.totalPrice)}
                </span>
              </div>
            )}
            <div className="flex items-center gap-4 text-xs">
              <button
                type="button"
                onClick={() => {
                  // recomeça a escolha do zero
                  setSelectedServices([]);
                  setSelectedDate("");
                  setSelectedTime("");
                  setStep("service");
                }}
                className="text-primary hover:underline"
              >
                Trocar
              </button>
              <button
                type="button"
                onClick={() => setStep("service")}
                disabled={selectedServices.length >= MAX_SERVICES}
                className="text-primary hover:underline disabled:opacity-50 disabled:no-underline"
              >
                Adicionar serviços
              </button>
            </div>
          </div>

          {/* Calendar */}
          <div>
            <h3 className="font-semibold text-foreground mb-4">
              Escolha uma data
            </h3>
            <Card className="p-4">
              {/* Month navigation */}
              <div className="flex items-center justify-between mb-4">
                <button
                  onClick={() => {
                    const d = new Date(
                      currentMonth.year,
                      currentMonth.month - 1,
                    );
                    if (d >= new Date(today.getFullYear(), today.getMonth())) {
                      setCurrentMonth({
                        year: d.getFullYear(),
                        month: d.getMonth(),
                      });
                    }
                  }}
                  className="size-8 rounded-lg flex items-center justify-center hover:bg-muted transition-colors text-muted-foreground"
                >
                  <svg
                    className="size-4"
                    fill="none"
                    stroke="currentColor"
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth={2}
                      d="M15.75 19.5L8.25 12l7.5-7.5"
                    />
                  </svg>
                </button>
                <span className="font-semibold text-foreground text-sm">
                  {MONTH_NAMES[currentMonth.month]} {currentMonth.year}
                </span>
                <button
                  onClick={() => {
                    const d = new Date(
                      currentMonth.year,
                      currentMonth.month + 1,
                    );
                    setCurrentMonth({
                      year: d.getFullYear(),
                      month: d.getMonth(),
                    });
                  }}
                  className="size-8 rounded-lg flex items-center justify-center hover:bg-muted transition-colors text-muted-foreground"
                >
                  <svg
                    className="size-4"
                    fill="none"
                    stroke="currentColor"
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth={2}
                      d="M8.25 4.5l7.5 7.5-7.5 7.5"
                    />
                  </svg>
                </button>
              </div>

              {/* Day headers */}
              <div className="grid grid-cols-7 mb-2">
                {DAY_NAMES.map((d) => (
                  <div
                    key={d}
                    className="text-center text-xs font-medium text-muted-foreground py-1"
                  >
                    {d}
                  </div>
                ))}
              </div>

              {/* Day cells */}
              <div className="grid grid-cols-7 gap-0.5">
                {Array.from({ length: firstDayOfMonth(currentMonth.year, currentMonth.month) }).map(
                  (_, i) => (
                    <div key={`e${i}`} />
                  )
                )}
                {Array.from({
                  length: daysInMonth(currentMonth.year, currentMonth.month),
                }).map((_, i) => {
                  const day = i + 1
                  const dateStr = toDateStr(currentMonth.year, currentMonth.month, day)
                  const disabled = isDateDisabled(currentMonth.year, currentMonth.month, day)
                  const selected = selectedDate === dateStr
                  const isToday =
                    dateStr === `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`

                  return (
                    <button
                      key={day}
                      disabled={disabled}
                      onClick={() => {
                        setSelectedDate(dateStr)
                        setSelectedTime('')
                      }}
                      className={`aspect-square rounded-lg text-sm font-medium transition-all ${
                        selected
                          ? 'bg-primary text-primary-foreground'
                          : disabled
                            ? 'text-muted-foreground/30 cursor-not-allowed'
                            : isToday
                              ? 'border border-primary text-primary hover:bg-primary/10'
                              : 'hover:bg-muted text-foreground'
                      }`}
                    >
                      {day}
                    </button>
                  )
                })}
              </div>

              <div className="flex gap-5 mt-4 pt-3 border-t border-border text-xs text-muted-foreground">
                <span className="flex items-center gap-1.5">
                  <span className="size-3 rounded-full bg-primary inline-block" /> Selecionado
                </span>
                <span className="flex items-center gap-1.5">
                  <span className="size-3 rounded-full border border-primary inline-block" /> Hoje
                </span>
                <span className="flex items-center gap-1.5">
                  <span className="size-3 rounded-sm bg-muted inline-block opacity-40" />{' '}
                  Indisponível
                </span>
              </div>
            </Card>
          </div>

          {/* Time slots */}
          {selectedDate && (
            <div>
              <h3 className="font-semibold text-foreground mb-1">Horários disponíveis</h3>
              <p className="text-xs text-muted-foreground mb-4 capitalize">
                {fmtDateDisplay(selectedDate)}
              </p>
              {submitError && (
                <div
                  role="alert"
                  className="mb-4 p-3 bg-destructive/10 border border-destructive/20 rounded-lg text-sm text-destructive"
                >
                  {submitError}
                </div>
              )}
              {isLoadingAvailability ? (
                <div className="text-sm text-muted-foreground">Carregando horários...</div>
              ) : isAvailabilityError ? (
                <div className="p-4 bg-destructive/10 border border-destructive/20 rounded-lg text-sm text-destructive text-center">
                  Não foi possível carregar os horários.{' '}
                  <button className="underline" onClick={() => void refetchAvailability()}>
                    Tentar novamente
                  </button>
                </div>
              ) : (
                <>
                  <div className="grid grid-cols-4 sm:grid-cols-6 gap-2">
                    {availability?.availableTimes.map((time) => (
                      <button
                        key={time}
                        onClick={() => {
                          setSelectedTime(time)
                          setSubmitError('')
                        }}
                        className={`py-2.5 rounded-lg text-sm font-medium transition-all ${
                          selectedTime === time
                            ? "bg-primary text-primary-foreground"
                            : "bg-card border border-border hover:border-primary text-foreground"
                        }`}
                      >
                        {time.substring(0, 5)}
                      </button>
                    ))}
                  </div>
                  {availability && availability.availableTimes.length === 0 && (
                    <div className="mt-4 p-4 bg-destructive/10 border border-destructive/20 rounded-lg text-sm text-destructive text-center">
                      {selectedServices.length > 1
                        ? `Esses serviços juntos (${fmtDuration(summary.totalDuration)}) não cabem neste dia. Escolha outra data ou remova um serviço.`
                        : 'Não há horários livres neste dia. Por favor, escolha outra data.'}
                    </div>
                  )}
                </>
              )}
            </div>
          )}

          <Button
            size="lg"
            className="w-full"
            disabled={!selectedDate || !selectedTime}
            onClick={() => setStep('contact')}
          >
            Continuar
          </Button>
        </div>
      )}

      {/* ── Step: Contact ── */}
      {step === 'contact' && (
        <div className="space-y-6">
          {/* Summary */}
          <div className="p-4 bg-secondary border border-border rounded-xl space-y-2 text-sm">
            <div className="space-y-1">
              {schedule.map((slot) => (
                <div key={slot.service.id} className="flex items-center justify-between gap-3">
                  <span className="font-medium text-foreground">{slot.service.name}</span>
                  <span className="text-muted-foreground">
                    {slot.start}–{slot.end}
                  </span>
                </div>
              ))}
            </div>
            <div className="border-t border-border pt-2 space-y-2">
              {[
                { label: "Data", value: selectedDate ? fmtDateDisplay(selectedDate) : "" },
                {
                  label: selectedServices.length > 1 ? "Duração total" : "Duração",
                  value: fmtDuration(summary.totalDuration),
                },
                { label: "Valor", value: fmtPrice(summary.totalPrice) },
              ].map(({ label, value }) => (
                <div key={label} className="flex items-center justify-between">
                  <span className="text-muted-foreground">{label}</span>
                  <span className="font-medium text-foreground capitalize">{value}</span>
                </div>
              ))}
            </div>
          </div>

          <div className="space-y-4">
            <Input
              label="Nome completo"
              placeholder="Ana Luíza Santos"
              required
              value={formData.name}
              onChange={(e) => {
                setFormData((p) => ({ ...p, name: e.target.value }))
                if (errors.name) setErrors((p) => ({ ...p, name: '' }))
              }}
              error={errors.name}
            />
            <Input
              label="Telefone / WhatsApp"
              placeholder="(11) 99999-9999"
              required
              value={formData.phone}
              onChange={(e) => handlePhoneChange(e.target.value)}
              error={errors.phone}
              inputMode="tel"
            />
            <Input
              label="E-mail"
              placeholder="ana@email.com"
              type="email"
              value={formData.email}
              onChange={(e) => {
                setFormData((p) => ({ ...p, email: e.target.value }));
                if (errors.email) setErrors((p) => ({ ...p, email: "" }));
              }}
              error={errors.email}
              hint="Opcional — para receber confirmação por e-mail"
            />
            <Textarea
              label="Observações"
              placeholder="Ex: preferência de tom, alguma alergia, referências..."
              value={formData.notes}
              onChange={(e) =>
                setFormData((p) => ({ ...p, notes: e.target.value }))
              }
              rows={3}
              hint="Opcional"
            />
          </div>

          <Button
            size="lg"
            className="w-full"
            loading={submitting}
            onClick={handleSubmit}
          >
            Confirmar Agendamento
          </Button>

          <p className="text-xs text-muted-foreground text-center">
            Cancelamentos devem ser feitos com pelo menos 2 horas de
            antecedência pelo WhatsApp <strong>(11) 98765-4321</strong>.
          </p>
        </div>
      )}

      {/* ── Step: Success ── */}
      {step === "success" && confirmedAppointment && (
        <div className="text-center">
          <div className="size-20 bg-success/10 rounded-full flex items-center justify-center mx-auto mb-6">
            <svg
              className="size-10 text-success"
              fill="none"
              stroke="currentColor"
              viewBox="0 0 24 24"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={1.5}
                d="M9 12.75L11.25 15 15 9.75M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
              />
            </svg>
          </div>
          <h2
            className="text-2xl font-semibold text-foreground mb-2"
            style={{ fontFamily: "var(--font-display)" }}
          >
            Agendamento Confirmado!
          </h2>
          <p className="text-muted-foreground mb-8">
            Seu horário foi reservado com sucesso. Te esperamos!
          </p>

          <Card className="p-6 text-left mb-6">
            <div
              className="font-semibold text-foreground border-b border-border pb-3 mb-4"
              style={{ fontFamily: "var(--font-display)" }}
            >
              Resumo do agendamento
            </div>
            <div className="space-y-3 text-sm">
              {[
                { label: "Reserva", value: confirmedAppointment.reservationCode },
                { label: "Cliente", value: confirmedAppointment.client.name },
                {
                  label: confirmedAppointment.items.length > 1 ? "Serviços" : "Serviço",
                  value: (
                    <ul className="space-y-1 text-right normal-case">
                      {[...confirmedAppointment.items]
                        .sort((x, y) => x.startDateTime.localeCompare(y.startDateTime))
                        .map((item) => (
                          <li key={item.id}>
                            {item.serviceName}{" "}
                            <span className="text-muted-foreground font-normal">
                              {item.startDateTime.slice(11, 16)}–{item.endDateTime.slice(11, 16)} ·{" "}
                              {item.professionalName}
                            </span>
                          </li>
                        ))}
                    </ul>
                  ),
                },
                {
                  label: "Data",
                  value: fmtDateDisplay(confirmedAppointment.items[0].startDateTime.slice(0, 10)),
                },
                {
                  label: confirmedAppointment.items.length > 1 ? "Duração total" : "Duração estimada",
                  value: fmtDuration(
                    confirmedAppointment.items.reduce((sum, i) => sum + i.plannedDuration, 0),
                  ),
                },
                {
                  label: "Valor",
                  value: fmtPrice(confirmedAppointment.totalPrice),
                },
              ].map(({ label, value }) => (
                <div key={label} className="flex items-center justify-between">
                  <span className="text-muted-foreground">{label}</span>
                  <span className="font-medium text-foreground capitalize">
                    {value}
                  </span>
                </div>
              ))}
              <div className="flex items-center justify-between pt-2 border-t border-border">
                <span className="text-muted-foreground">Status</span>
                <StatusBadge status="agendado" />
              </div>
            </div>
          </Card>

          <div className="bg-muted rounded-xl p-4 text-sm text-muted-foreground mb-8 text-left">
            <div className="flex gap-3">
              <svg
                className="size-5 shrink-0 text-primary mt-0.5"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={1.5}
                  d="M11.25 11.25l.041-.02a.75.75 0 011.063.852l-.708 2.836a.75.75 0 001.063.853l.041-.021M21 12a9 9 0 11-18 0 9 9 0 0118 0zm-9-3.75h.008v.008H12V8.25z"
                />
              </svg>
              <span>
                <strong className="text-foreground">Lembrete:</strong> Para
                cancelar ou reagendar, entre em contato pelo WhatsApp{" "}
                <strong className="text-foreground">(11) 98765-4321</strong> com
                pelo menos 2 horas de antecedência.
              </span>
            </div>
          </div>

          <div className="flex gap-3 justify-center flex-wrap">
            <Button variant="outline" onClick={resetForm}>
              Novo Agendamento
            </Button>
            <Button onClick={onHome}>Voltar ao Início</Button>
          </div>
        </div>
      )}
    </div>
  );
}
