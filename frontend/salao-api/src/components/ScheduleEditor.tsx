import { useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Button, Spinner } from './ui'
import { useSchedule } from '@/hooks/useSchedule'
import { saveSchedule } from '@/services/professionals'
import { getApiErrorMessage } from '@/utils/apiError'
import type { ScheduleSlot } from '@/interfaces/ScheduleSlot'

const DAYS: [ScheduleSlot['dayOfWeek'], string][] = [
  ['MONDAY', 'Segunda-feira'],
  ['TUESDAY', 'Terça-feira'],
  ['WEDNESDAY', 'Quarta-feira'],
  ['THURSDAY', 'Quinta-feira'],
  ['FRIDAY', 'Sexta-feira'],
  ['SATURDAY', 'Sábado'],
  ['SUNDAY', 'Domingo'],
]

const inputClass = 'h-9 px-2 rounded-lg border border-border text-sm bg-card'

function Editor({ url, initial }: { url: string; initial: ScheduleSlot[] }) {
  const queryClient = useQueryClient()
  const [slots, setSlots] = useState<ScheduleSlot[]>(() =>
    initial
      .map((s) => ({ ...s, startTime: s.startTime.slice(0, 5), endTime: s.endTime.slice(0, 5) }))
      .sort((a, b) => a.startTime.localeCompare(b.startTime)),
  )
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const change = (next: ScheduleSlot[]) => {
    setSlots(next)
    setMessage('')
    setError('')
  }

  const save = async () => {
    setSaving(true)
    setError('')
    try {
      await saveSchedule(url, DAYS.flatMap(([day]) => slots.filter((s) => s.dayOfWeek === day)))
      setMessage('Expediente salvo.')
      await queryClient.invalidateQueries({ queryKey: ['schedule', url] })
    } catch (failure) {
      setError(getApiErrorMessage(failure, 'Não foi possível salvar o expediente.'))
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      <p className="text-sm text-muted-foreground mb-4">
        A mudança vale para novos horários. Os já marcados continuam como estão.
      </p>
      <div className="bg-card border border-border rounded-xl divide-y divide-border">
        {DAYS.map(([day, label]) => {
          const daySlots = slots.filter((s) => s.dayOfWeek === day)
          return (
            <div key={day} className="p-4">
              <div className="flex items-center justify-between gap-2">
                <span className="font-medium text-foreground">{label}</span>
                <button
                  type="button"
                  className="text-sm text-primary underline"
                  aria-label={`Adicionar intervalo em ${label}`}
                  onClick={() =>
                    change([...slots, { dayOfWeek: day, startTime: '09:00', endTime: '18:00', blocked: false }])
                  }
                >
                  Adicionar intervalo
                </button>
              </div>
              {daySlots.map((slot, index) => {
                const update = (patch: Partial<ScheduleSlot>) =>
                  change(slots.map((s) => (s === slot ? { ...s, ...patch } : s)))
                return (
                  <div key={slots.indexOf(slot)} className="flex flex-wrap items-center gap-2 mt-2">
                    <input type="time" className={inputClass} value={slot.startTime}
                      aria-label={`Início, ${label}, intervalo ${index + 1}`}
                      onChange={(e) => update({ startTime: e.target.value })} />
                    <span className="text-sm text-muted-foreground">às</span>
                    <input type="time" className={inputClass} value={slot.endTime}
                      aria-label={`Fim, ${label}, intervalo ${index + 1}`}
                      onChange={(e) => update({ endTime: e.target.value })} />
                    {slot.blocked && <span className="text-xs text-muted-foreground">bloqueado</span>}
                    <button
                      type="button"
                      className="text-sm text-destructive underline"
                      aria-label={`Remover intervalo ${index + 1} de ${label}`}
                      onClick={() => change(slots.filter((s) => s !== slot))}
                    >
                      Remover
                    </button>
                  </div>
                )
              })}
              {daySlots.length === 0 && <p className="text-sm text-muted-foreground mt-1">Sem atendimento</p>}
            </div>
          )
        })}
      </div>
      {error && <p role="alert" className="text-sm text-destructive mt-3">{error}</p>}
      {message && <p role="status" className="text-sm text-muted-foreground mt-3">{message}</p>}
      <Button className="mt-4" loading={saving} onClick={() => void save()}>
        Salvar expediente
      </Button>
    </>
  )
}

export default function ScheduleEditor({ url }: { url: string }) {
  const { data, isPending, isError, refetch } = useSchedule(url)

  if (isPending) {
    return (
      <div className="flex items-center justify-center gap-3 py-12 text-muted-foreground">
        <Spinner />
        <span>Carregando expediente…</span>
      </div>
    )
  }
  if (isError) {
    return (
      <div className="text-center py-12">
        <p className="text-sm text-muted-foreground mb-4">Não foi possível carregar o expediente.</p>
        <Button variant="outline" onClick={() => void refetch()}>Tentar novamente</Button>
      </div>
    )
  }
  return <Editor url={url} initial={data} />
}
