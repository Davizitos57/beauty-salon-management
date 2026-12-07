import { useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Badge, Button, Input, Spinner } from '../../components/ui'
import ScheduleEditor from '../../components/ScheduleEditor'
import {
  fetchColleagues,
  fetchProfessionals,
  resetProfessionalPassword,
  saveProfessional,
  setProfessionalActive,
} from '@/services/professionals'
import { getApiErrorMessage } from '@/utils/apiError'
import type { Professional, ProfessionalPayload } from '@/interfaces/Professional'
import type { Service } from '@/interfaces/Service'

const EMPTY: ProfessionalPayload = { name: '', email: '', cellphoneNumber: '', serviceIds: [], admin: false }

function ProfessionalForm({ professional, services, isOwn, onSaved, onCancel }: {
  professional?: Professional
  services: Service[]
  isOwn: boolean
  onSaved: () => void
  onCancel: () => void
}) {
  const [form, setForm] = useState<ProfessionalPayload>(() =>
    professional
      ? {
          name: professional.name,
          email: professional.email,
          cellphoneNumber: professional.cellphoneNumber,
          serviceIds: professional.serviceIds,
          admin: professional.admin,
        }
      : EMPTY,
  )
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const field = (key: 'name' | 'email' | 'cellphoneNumber') => ({
    value: form[key],
    onChange: (e: React.ChangeEvent<HTMLInputElement>) => setForm({ ...form, [key]: e.target.value }),
  })

  const toggleService = (id: string) =>
    setForm({
      ...form,
      serviceIds: form.serviceIds.includes(id)
        ? form.serviceIds.filter((s) => s !== id)
        : [...form.serviceIds, id],
    })

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      await saveProfessional(form, professional?.id)
      onSaved()
    } catch (failure) {
      setError(getApiErrorMessage(failure, 'Não foi possível salvar o cadastro.'))
      setSaving(false)
    }
  }

  return (
    <form onSubmit={submit} className="bg-card border border-border rounded-xl p-5 space-y-4">
      <h2 className="font-semibold text-foreground">
        {professional ? `Editar ${professional.name}` : 'Nova profissional'}
      </h2>
      <Input label="Nome" required {...field('name')} />
      <Input label="E-mail" type="email" required {...field('email')} />
      <Input label="Telefone" required {...field('cellphoneNumber')} />
      <fieldset>
        <legend className="text-sm font-medium text-foreground mb-2">Serviços que atende</legend>
        <div className="grid sm:grid-cols-2 gap-1">
          {services.map((service) => (
            <label key={service.id} className="flex items-center gap-2 text-sm">
              <input type="checkbox" checked={form.serviceIds.includes(String(service.id))}
                onChange={() => toggleService(String(service.id))} />
              {service.name}
            </label>
          ))}
        </div>
      </fieldset>
      <div>
        <label className="flex items-center gap-2 text-sm">
          <input type="checkbox" checked={form.admin} disabled={isOwn}
            aria-describedby="admin-hint"
            onChange={(e) => setForm({ ...form, admin: e.target.checked })} />
          Dar os mesmos privilégios de administradora
        </label>
        <p id="admin-hint" className="text-xs text-muted-foreground mt-1">
          Sem essa opção, ela só consulta as colegas, responde dúvidas e cuida da própria agenda.
          Serviços e cadastros ficam com a administradora.
        </p>
      </div>
      {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
      <div className="flex gap-2">
        <Button type="submit" loading={saving}>Salvar</Button>
        <Button type="button" variant="outline" onClick={onCancel}>Cancelar</Button>
      </div>
    </form>
  )
}

type Panel = { type: 'list' } | { type: 'form'; professional?: Professional } | { type: 'schedule'; professional: Professional }

function ColleagueList({ services }: { services: Service[] }) {
  const { data, isPending, isError, refetch } = useQuery({ queryKey: ['professionals'], queryFn: fetchColleagues })

  const serviceNames = (ids: string[]) =>
    services.filter((s) => ids.includes(String(s.id))).map((s) => s.name).join(', ')

  return (
    <div className="p-4 md:p-6 max-w-3xl mx-auto">
      <h1 className="text-2xl font-semibold text-foreground mb-6" style={{ fontFamily: 'var(--font-display)' }}>
        Profissionais
      </h1>
      {isPending ? (
        <Spinner />
      ) : isError ? (
        <div className="text-center py-12">
          <p className="text-sm text-muted-foreground mb-4">Não foi possível carregar as profissionais.</p>
          <Button variant="outline" onClick={() => void refetch()}>Tentar novamente</Button>
        </div>
      ) : (
        <ul className="bg-card border border-border rounded-xl divide-y divide-border">
          {data.map((p) => (
            <li key={p.id} className="p-4">
              <span className="font-medium text-foreground">{p.name}</span>
              <p className="text-sm text-muted-foreground">{p.cellphoneNumber}</p>
              <p className="text-sm text-muted-foreground">{serviceNames(p.serviceIds)}</p>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

interface ProfessionalsProps {
  ownId: string | null
  services: Service[]
  /** Sem acesso de admin: apenas consulta */
  readOnly?: boolean
}

export default function Professionals({ readOnly = false, ...props }: ProfessionalsProps) {
  return readOnly ? <ColleagueList services={props.services} /> : <ManageProfessionals {...props} />
}

function ManageProfessionals({ ownId, services }: { ownId: string | null; services: Service[] }) {
  const queryClient = useQueryClient()
  const { data, isPending, isError, refetch } = useQuery({ queryKey: ['professionals'], queryFn: fetchProfessionals })
  const [panel, setPanel] = useState<Panel>({ type: 'list' })
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  const reload = () => queryClient.invalidateQueries({ queryKey: ['professionals'] })

  const open = (next: Panel) => {
    setPanel(next)
    setMessage('')
    setError('')
  }

  const run = async (action: () => Promise<void>, success: string) => {
    setMessage('')
    setError('')
    try {
      await action()
      setMessage(success)
      await reload()
    } catch (failure) {
      setError(getApiErrorMessage(failure, 'Não foi possível concluir a operação.'))
    }
  }

  const reset = (p: Professional) => {
    if (window.confirm(`Restaurar a senha padrão de ${p.name}? A senha atual deixa de funcionar.`)) {
      void run(
        () => resetProfessionalPassword(p.id),
        `Senha padrão restaurada. ${p.name} precisará trocá-la no próximo acesso.`,
      )
    }
  }

  return (
    <div className="p-4 md:p-6 max-w-3xl mx-auto">
      <div className="flex flex-wrap items-center justify-between gap-3 mb-6">
        <h1 className="text-2xl font-semibold text-foreground" style={{ fontFamily: 'var(--font-display)' }}>
          Profissionais
        </h1>
        {panel.type === 'list' && <Button onClick={() => open({ type: 'form' })}>Nova profissional</Button>}
      </div>

      {error && <p role="alert" className="text-sm text-destructive mb-3">{error}</p>}
      {message && <p role="status" className="text-sm text-muted-foreground mb-3">{message}</p>}

      {panel.type === 'form' ? (
        <ProfessionalForm
          professional={panel.professional}
          services={services}
          isOwn={panel.professional?.id === ownId}
          onCancel={() => open({ type: 'list' })}
          onSaved={() => {
            open({ type: 'list' })
            setMessage(
              panel.professional
                ? 'Cadastro atualizado.'
                : 'Cadastro criado. No primeiro acesso, a senha padrão precisa ser trocada.',
            )
            void reload()
          }}
        />
      ) : panel.type === 'schedule' ? (
        <>
          <div className="flex items-center justify-between gap-2 mb-2">
            <h2 className="font-semibold text-foreground">Expediente de {panel.professional.name}</h2>
            <Button variant="outline" onClick={() => open({ type: 'list' })}>Voltar</Button>
          </div>
          <ScheduleEditor url={`/professionals/${panel.professional.id}/schedule`} />
        </>
      ) : isPending ? (
        <Spinner />
      ) : isError ? (
        <div className="text-center py-12">
          <p className="text-sm text-muted-foreground mb-4">Não foi possível carregar as profissionais.</p>
          <Button variant="outline" onClick={() => void refetch()}>Tentar novamente</Button>
        </div>
      ) : (
        <ul className="bg-card border border-border rounded-xl divide-y divide-border">
          {data.map((p) => (
            <li key={p.id} className="p-4">
              <div className="flex flex-wrap items-center gap-2">
                <span className="font-medium text-foreground">{p.name}</span>
                {p.admin && <Badge variant="primary">Admin</Badge>}
                {!p.active && <Badge variant="muted">Desativada</Badge>}
                {p.mustChangePassword && <Badge variant="muted">Senha padrão</Badge>}
              </div>
              <p className="text-sm text-muted-foreground">{p.email} · {p.cellphoneNumber}</p>
              <div className="flex flex-wrap gap-4 mt-2 text-sm">
                <button type="button" className="text-primary underline" aria-label={`Editar ${p.name}`}
                  onClick={() => open({ type: 'form', professional: p })}>Editar</button>
                <button type="button" className="text-primary underline" aria-label={`Expediente de ${p.name}`}
                  onClick={() => open({ type: 'schedule', professional: p })}>Expediente</button>
                {p.id !== ownId && (
                  <>
                    <button type="button" className="text-primary underline"
                      aria-label={`Restaurar senha padrão de ${p.name}`}
                      onClick={() => reset(p)}>Restaurar senha padrão</button>
                    <button type="button" className="text-destructive underline"
                      aria-label={`${p.active ? 'Desativar' : 'Reativar'} ${p.name}`}
                      onClick={() =>
                        void run(() => setProfessionalActive(p.id, !p.active),
                          p.active ? 'Profissional desativada.' : 'Profissional reativada.')
                      }>{p.active ? 'Desativar' : 'Reativar'}</button>
                  </>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
