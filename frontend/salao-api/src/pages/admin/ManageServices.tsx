import { useState } from 'react'
import { Button, Input, Textarea, Badge } from '../../components/ui'
import type { BusinessHours } from '@/interfaces/BusinessHours'
import { updateBusinessHours } from '@/services/businessHoursApi'
import { useBusinessHours } from '@/hooks/useBusinessHours'
import { Service } from '@/interfaces/Service'
import { useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { createService, updateService, changeServiceStatus} from '@/services/salonServices'

interface ManageServicesProps {
  services: Service[] | undefined
}
interface ServiceFormData {
  name: string
  description: string
  price: string
  duration: string
  category: Service['category']
  popular: boolean
}

const CATEGORY_LABELS: Record<Service['category'], string> = {
  HAIR: 'Cabelo',
  NAILS: 'Unhas',
  AESTHETIC: 'Estética',
  EYEBROW: 'Sobrancelhas',
}

const DAY_LABELS: Record<BusinessHours['dayOfWeek'], string> = {
  MONDAY: 'Segunda-feira',
  TUESDAY: 'Terça-feira',
  WEDNESDAY: 'Quarta-feira',
  THURSDAY: 'Quinta-feira',
  FRIDAY: 'Sexta-feira',
  SATURDAY: 'Sábado',
  SUNDAY: 'Domingo',
}

const EMPTY_FORM: ServiceFormData = {
  name: '',
  description: '',
  price: '',
  duration: '',
  category: 'HAIR',
  popular: false,
}

export default function ManageServices({ services }: ManageServicesProps) {
  const [tab, setTab] = useState<'services' | 'hours'>('services')
  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState<string | null>(null)
  const [form, setForm] = useState<ServiceFormData>(EMPTY_FORM)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const hoursQuery = useBusinessHours(tab === 'hours')
  const [hoursDraft, setHoursDraft] = useState<BusinessHours[] | null>(null)
  const hours = hoursDraft ?? hoursQuery.data ?? []
  const [hoursSaved, setHoursSaved] = useState(false)
  const [isSavingHours, setIsSavingHours] = useState(false)
  const [hoursError, setHoursError] = useState('')
  const queryClient = useQueryClient()
  const [isSaving, setIsSaving] = useState(false)
  const [saveError, setSaveError] = useState('')
  const [statusUpdatingId, setStatusUpdatingId] = useState<string | null>(null)
  const [statusError, setStatusError] = useState('')

  const validate = () => {
    const errs: Record<string, string> = {}
    const price = Number(form.price)
    const duration = Number(form.duration)
    if (!form.name.trim()) errs.name = 'Nome é obrigatório'
    if (!form.price.trim() || !Number.isFinite(price) || price <= 0 || !/^\d+(\.\d{1,2})?$/.test(form.price.trim())) {
      errs.price = 'Informe um preço válido com até duas casas decimais'
    }
    if (!form.duration.trim() || !Number.isInteger(duration) || duration <= 0) {
      errs.duration = 'Informe uma duração inteira maior que zero'
    }
    setErrors(errs)
    return Object.keys(errs).length === 0
  }

  const handleSave = async () => {
    if (!validate() || isSaving) return

    const currentService = editingId ? services?.find((service) => service.id === editingId) : undefined

    if (editingId && !currentService) {
      setSaveError('Serviço não encontrado. Atualize a lista e tente novamente.')
      return
    }

    setIsSaving(true)
    setSaveError('')

    try {
      const payload = {
        name: form.name.trim(),
        description: form.description.trim(),
        observations: currentService?.observations ?? '',
        price: Number(form.price),
        duration: Number(form.duration),
        category: form.category,
        popular: form.popular,
      }

      if (editingId) {
        await updateService(editingId, payload)
      }
      else {
        await createService(payload)
      }

      await Promise.all([
        queryClient.invalidateQueries({
          queryKey: ['services', 'admin'],
        }),
        queryClient.invalidateQueries({
          queryKey: ['service-data'],
        }),
      ])

      setShowForm(false)
      setEditingId(null)
      setForm(EMPTY_FORM)
      setErrors({})
      setSaveError('')

    }
    catch (error) {
      if (isAxiosError(error)) {
        const status = error.response?.status

        if (status === 400) {
          setSaveError('Dados inválidos. Verifique os campos do serviço.')
        }
        else if (status === 401 || status === 403) {
          setSaveError('Não foi possível autorizar a operação. Verifique sua sessão.')
        }
        else if (status === 404) {
          setSaveError('Serviço não encontrado no banco de dados.')
        }
        else {
          setSaveError('Não foi possível salvar o serviço. Tente novamente.')
        }
      }
      else {
        setSaveError('Ocorreu um erro inesperado ao salvar o serviço.')
      }
      console.error('Erro ao salvar serviço:', error)
    }
    finally {
      setIsSaving(false)
    }
  }

  const handleEdit = (s: Service) => {
    setForm({
      name: s.name,
      description: s.description,
      price: String(s.price),
      duration: String(s.duration),
      category: s.category,
      popular: s.popular ?? false,
    })
    setEditingId(s.id)
    setShowForm(true)
    setErrors({})
    setSaveError('')
  }

  const handleToggleStatus = async (service: Service) => {
    if (statusUpdatingId !== null) return

    const nextActive = !service.active
    const action = nextActive ? 'reativar' : 'desativar'

    const confirmed = window.confirm(
      `Deseja ${action} o serviço "${service.name}"?`
    )

    if (!confirmed) return

    setStatusUpdatingId(service.id)
    setStatusError('')

    try {
      await changeServiceStatus(service.id, nextActive)

      await Promise.all([
        queryClient.invalidateQueries({
          queryKey: ['services', 'admin'],
        }),
        queryClient.invalidateQueries({
          queryKey: ['service-data'],
        }),
      ])
    }
    catch (error) {
      if (isAxiosError(error)) {
        const status = error.response?.status

        if (status === 401 || status === 403) {
          setStatusError(
            'Não foi possível autorizar a operação. Verifique sua sessão.'
          )
        }
        else if (status === 404) {
          setStatusError('Serviço não encontrado no banco de dados.')
        }
        else {
          setStatusError(
            'Não foi possível alterar o status do serviço.'
          )
        }
      }
      else {
        setStatusError(
          'Ocorreu um erro inesperado ao alterar o serviço.'
        )
      }

      console.error('Erro ao alterar status:', error)
    }
    finally {
      setStatusUpdatingId(null)
    }
  }

  const updateHour = (dayOfWeek: BusinessHours['dayOfWeek'], changes: Partial<BusinessHours>) => {
    setHoursDraft((previous) => (previous ?? hoursQuery.data ?? []).map((hour) =>
      hour.dayOfWeek === dayOfWeek ? { ...hour, ...changes } : hour
    ))
    setHoursSaved(false)
    setHoursError('')
  }

  const handleSaveHours = async () => {
    if (isSavingHours || !hoursDraft || hours.length !== 7) return

    setHoursSaved(false)
    setHoursError('')

    for (const hour of hours) {
      if (!hour.open) continue

      if (!hour.startTime || !hour.endTime || hour.startTime.slice(0, 5) >= hour.endTime.slice(0, 5)) {
        setHoursError(`${DAY_LABELS[hour.dayOfWeek]}: informe uma abertura anterior ao fechamento.`)
        return
      }
    }

    const days = hours.map((hour) => ({
      ...hour,
      startTime: hour.open ? hour.startTime : null,
      endTime: hour.open ? hour.endTime : null,
    }))

    setIsSavingHours(true)

    try {
      const updated = await updateBusinessHours(days)
      await queryClient.cancelQueries({ queryKey: ['business-hours'] })
      queryClient.setQueryData(['business-hours'], updated)
      setHoursDraft(null)
      setHoursSaved(true)
      // O expediente afeta consultas de disponibilidade em outras telas.
      void queryClient.invalidateQueries({ predicate: (query) => query.queryKey[0] !== 'business-hours' })
    }
    catch (error) {
      const status = isAxiosError(error) ? error.response?.status : undefined

      if (status === 400) setHoursError('Horários inválidos. Verifique os campos informados.')
      else if (status === 401 || status === 403) setHoursError('Não foi possível autorizar a operação. Verifique sua sessão.')
      else setHoursError('Não foi possível salvar os horários. Tente novamente.')
    }
    finally {
      setIsSavingHours(false)
    }
  }

  return (
    <div className="p-4 md:p-6 max-w-4xl mx-auto">
      <div className="mb-6">
        <h1
          className="text-2xl font-semibold text-foreground"
          style={{ fontFamily: 'var(--font-display)' }}
        >
          Gerenciar
        </h1>
      </div>

      {/* Tabs */}
      <div className="flex gap-1 bg-muted rounded-lg p-1 mb-6 w-fit">
        {(['services', 'hours'] as const).map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-4 py-2 rounded-md text-sm font-medium transition-colors ${
              tab === t ? 'bg-card text-foreground shadow-sm' : 'text-muted-foreground hover:text-foreground'
            }`}
          >
            {t === 'services' ? 'Serviços' : 'Horários de Funcionamento'}
          </button>
        ))}
      </div>

      {/* Services tab */}
      {tab === 'services' && (
        <div>
          <div className="flex items-center justify-between mb-4">
            <div className="text-sm text-muted-foreground">
              {(services ?? []).length} serviços cadastrados
            </div>
            {!showForm && (
              <Button
                size="sm"
                onClick={() => {
                  setShowForm(true)
                  setEditingId(null)
                  setForm(EMPTY_FORM)
                  setErrors({})
                  setSaveError('')
                }}
              >
                + Novo Serviço
              </Button>
            )}
          </div>

          {showForm && (
            <div className="bg-card border border-border rounded-xl p-6 mb-6">
              <h3 className="font-semibold text-foreground mb-5">
                {editingId ? 'Editar Serviço' : 'Novo Serviço'}
              </h3>
              <div className="grid sm:grid-cols-2 gap-4">
                <div className="sm:col-span-2">
                  <Input
                    label="Nome do serviço"
                    placeholder="Ex: Corte Feminino"
                    required
                    value={form.name}
                    onChange={(e) => {
                      setForm((p) => ({ ...p, name: e.target.value }))
                      if (errors.name) setErrors((p) => ({ ...p, name: '' }))
                    }}
                    error={errors.name}
                  />
                </div>
                <div className="sm:col-span-2">
                  <Textarea
                    label="Descrição"
                    placeholder="Descreva o serviço de forma clara e detalhada..."
                    rows={3}
                    value={form.description}
                    onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))}
                  />
                </div>
                <Input
                  label="Preço (R$)"
                  placeholder="85"
                  required
                  value={form.price}
                  onChange={(e) => {
                    setForm((p) => ({ ...p, price: e.target.value }))
                    if (errors.price) setErrors((p) => ({ ...p, price: '' }))
                  }}
                  error={errors.price}
                  inputMode="numeric"
                />
                <Input
                  label="Duração (minutos)"
                  placeholder="60"
                  required
                  value={form.duration}
                  onChange={(e) => {
                    setForm((p) => ({ ...p, duration: e.target.value }))
                    if (errors.duration) setErrors((p) => ({ ...p, duration: '' }))
                  }}
                  error={errors.duration}
                  inputMode="numeric"
                />
                <div>
                  <label className="text-sm font-medium text-foreground block mb-1">
                    Categoria
                  </label>
                  <select
                    value={form.category}
                    onChange={(e) =>
                      setForm((p) => ({ ...p, category: e.target.value as Service['category'] }))
                    }
                    className="w-full h-10 px-3 rounded-lg border border-border bg-card text-sm focus:outline-none focus:ring-2 focus:ring-primary/40"
                  >
                    <option value="HAIR">Cabelo</option>
                    <option value="NAILS">Unhas</option>
                    <option value="AESTHETIC">Estética</option>
                    <option value="EYEBROW">Sobrancelhas</option>
                  </select>
                </div>
                <div className="flex items-end pb-0.5">
                  <label className="flex items-center gap-2 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={form.popular}
                      onChange={(e) => setForm((p) => ({ ...p, popular: e.target.checked }))}
                      className="size-4 rounded"
                      style={{ accentColor: 'oklch(0.60 0.09 12)' }}
                    />
                    <span className="text-sm font-medium text-foreground">Marcar como popular</span>
                  </label>
                </div>
              </div>
              {saveError && (
                <p
                  role="alert"
                  className="mt-4 text-sm text-destructive"
                >
                  {saveError}
                </p>
              )}
              <div className="flex gap-3 mt-5 pt-4 border-t border-border">
                <Button
                  onClick={() => void handleSave()}
                  disabled={isSaving} > {isSaving ? 'Salvando...' : editingId ? 'Salvar alterações' : 'Adicionar serviço'}
                </Button>
                <Button
                  variant="outline"
                  onClick={() => {
                    setShowForm(false)
                    setEditingId(null)
                    setForm(EMPTY_FORM)
                    setErrors({})
                    setSaveError('')
                  }}
                >
                  Cancelar
                </Button>
              </div>
            </div>
          )}

          <div className="space-y-2">
            {statusError && (
              <p role="alert" className="mb-4 text-sm text-destructive">
                {statusError}
              </p>
            )}
            {(services ?? []).map((service) => (
              <div
                key={service.id}
                className="bg-card border border-border rounded-xl p-4 flex items-center gap-4 hover:shadow-sm transition-shadow"
              >
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2 mb-1 flex-wrap">
                    <span className="font-medium text-foreground">{service.name}</span>
                    {!service.active && (
                      <Badge variant="muted">Inativo</Badge>
                    )}
                    {service.popular && <Badge variant="primary">Popular</Badge>}
                    <Badge variant="muted">
                      {CATEGORY_LABELS[service.category]}
                    </Badge>
                  </div>
                  <div className="flex items-center gap-4 text-xs text-muted-foreground">
                    <span>R$ {service.price.toFixed(2).replace('.', ',')}</span>
                    <span>{service.duration} min</span>
                  </div>
                </div>
                <div className="flex gap-1 shrink-0">
                  <button
                    onClick={() => handleEdit(service)}
                    className="size-8 rounded-lg hover:bg-muted flex items-center justify-center text-muted-foreground hover:text-foreground transition-colors"
                    title="Editar"
                  >
                    <svg className="size-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        strokeWidth={1.5}
                        d="M16.862 4.487l1.687-1.688a1.875 1.875 0 112.652 2.652L10.582 16.07a4.5 4.5 0 01-1.897 1.13L6 18l.8-2.685a4.5 4.5 0 011.13-1.897l8.932-8.931zm0 0L19.5 7.125"
                      />
                    </svg>
                  </button>
                    <button
                      type="button"
                      onClick={() => void handleToggleStatus(service)}
                      disabled={statusUpdatingId !== null}
                      className="h-8 px-3 rounded-lg text-xs font-medium border border-border hover:bg-muted transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                      title={service.active ? 'Desativar serviço' : 'Ativar serviço'} > {statusUpdatingId === service.id ? 'Atualizando...' : service.active
                          ? 'Desativar' : 'Ativar'}
                    </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Hours tab */}
      {tab === 'hours' && (
        <div className="bg-card border border-border rounded-xl overflow-hidden">
          {hoursQuery.isPending && (
            <p className="px-5 py-4 text-sm text-muted-foreground">Carregando horários...</p>
          )}
          {hoursQuery.isError && (
            <div className="px-5 py-4 space-y-3">
              <p role="alert" className="text-sm text-destructive">Não foi possível carregar os horários de funcionamento.</p>
              <Button size="sm" variant="outline" onClick={() => void hoursQuery.refetch()}>Tentar novamente</Button>
            </div>
          )}
          {!hoursQuery.isError && hours.map((h, i) => (
            <div
              key={h.dayOfWeek}
              className={`flex items-center gap-4 px-5 py-4 ${i > 0 ? 'border-t border-border' : ''}`}
            >
              <div className="w-36 text-sm font-medium text-foreground shrink-0">{DAY_LABELS[h.dayOfWeek]}</div>
              <label className="flex items-center gap-2 cursor-pointer shrink-0">
                <input
                  type="checkbox"
                  checked={h.open}
                  disabled={isSavingHours}
                  aria-label={`${DAY_LABELS[h.dayOfWeek]}: aberto`}
                  onChange={(e) => updateHour(h.dayOfWeek, { open: e.target.checked })}
                  className="size-4 rounded"
                  style={{ accentColor: 'oklch(0.60 0.09 12)' }}
                />
                <span className={`text-xs font-medium ${h.open ? 'text-success' : 'text-muted-foreground'}`}>
                  {h.open ? 'Aberto' : 'Fechado'}
                </span>
              </label>
              {h.open && (
                <div className="flex items-center gap-2 ml-auto">
                  <input
                    type="time"
                    value={h.startTime?.slice(0, 5) ?? ''}
                    disabled={isSavingHours}
                    aria-label={`${DAY_LABELS[h.dayOfWeek]}: abertura`}
                    onChange={(e) => updateHour(h.dayOfWeek, { startTime: e.target.value || null })}
                    className="h-8 px-2 text-sm rounded-lg border border-border bg-card focus:outline-none focus:ring-2 focus:ring-primary/40"
                  />
                  <span className="text-muted-foreground text-sm">até</span>
                  <input
                    type="time"
                    value={h.endTime?.slice(0, 5) ?? ''}
                    disabled={isSavingHours}
                    aria-label={`${DAY_LABELS[h.dayOfWeek]}: fechamento`}
                    onChange={(e) => updateHour(h.dayOfWeek, { endTime: e.target.value || null })}
                    className="h-8 px-2 text-sm rounded-lg border border-border bg-card focus:outline-none focus:ring-2 focus:ring-primary/40"
                  />
                </div>
              )}
            </div>
          ))}
          {hours.length === 7 && !hoursQuery.isError && (
            <div className="px-5 py-4 border-t border-border space-y-3">
              {hoursError && <p role="alert" className="text-sm text-destructive">{hoursError}</p>}
              <p className="text-xs text-muted-foreground">Alterações afetam novas reservas e reagendamentos, sem cancelar agendamentos existentes.</p>
              <div className="flex flex-wrap items-center gap-3">
                <Button size="sm" onClick={() => void handleSaveHours()} disabled={isSavingHours || !hoursDraft}>
                  {isSavingHours ? 'Salvando...' : hoursSaved ? '✓ Salvo!' : 'Salvar horários'}
                </Button>
                {hoursDraft && (
                  <Button size="sm" variant="outline" disabled={isSavingHours} onClick={() => {
                    setHoursDraft(null)
                    setHoursSaved(false)
                    setHoursError('')
                  }}>Descartar alterações</Button>
                )}
                {hoursSaved && <span role="status" className="text-xs text-success">Horários atualizados com sucesso.</span>}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  )
}