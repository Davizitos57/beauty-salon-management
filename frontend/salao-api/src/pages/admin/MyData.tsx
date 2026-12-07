import { useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Button, Input, Spinner } from '../../components/ui'
import PasswordForm from '../../components/PasswordForm'
import { fetchProfile, saveProfile } from '@/services/professionals'
import { getApiErrorMessage } from '@/utils/apiError'
import type { Profile } from '@/interfaces/Professional'

interface MyDataProps {
  /** O backend encerrou a sessão (e-mail ou senha mudaram) */
  onSessionEnded: (notice: string) => void
  onSaved?: () => void
}

function ProfileForm({ profile, onSessionEnded, onSaved }: MyDataProps & { profile: Profile }) {
  const queryClient = useQueryClient()
  const [form, setForm] = useState<Profile>({
    name: profile.name,
    email: profile.email,
    cellphoneNumber: profile.cellphoneNumber,
  })
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const field = (key: keyof Profile) => ({
    value: form[key],
    onChange: (e: React.ChangeEvent<HTMLInputElement>) => {
      setForm({ ...form, [key]: e.target.value })
      setMessage('')
    },
  })

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      const { reloginRequired } = await saveProfile(form)
      if (reloginRequired) {
        onSessionEnded('E-mail alterado. Entre com o novo e-mail.')
        return
      }
      setMessage('Dados salvos.')
      void queryClient.invalidateQueries({ queryKey: ['profile'] })
      onSaved?.()
    } catch (failure) {
      setError(getApiErrorMessage(failure, 'Não foi possível salvar os dados.'))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={submit} className="space-y-4">
      <Input label="Nome" required {...field('name')} />
      <Input label="E-mail" type="email" required hint="É o seu usuário de acesso." {...field('email')} />
      <Input label="Telefone" required {...field('cellphoneNumber')} />
      {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
      {message && <p role="status" className="text-sm text-muted-foreground">{message}</p>}
      <Button type="submit" loading={saving}>Salvar dados</Button>
    </form>
  )
}

export default function MyData({ onSessionEnded, onSaved }: MyDataProps) {
  const { data, isPending, isError } = useQuery({ queryKey: ['profile'], queryFn: fetchProfile })

  return (
    <div className="p-4 md:p-6 max-w-xl mx-auto space-y-6">
      <h1 className="text-2xl font-semibold text-foreground" style={{ fontFamily: 'var(--font-display)' }}>
        Meus dados
      </h1>
      <section className="bg-card border border-border rounded-xl p-5">
        {isPending ? <Spinner /> : isError ? (
          <p className="text-sm text-muted-foreground">Não foi possível carregar os dados.</p>
        ) : (
          <ProfileForm profile={data} onSessionEnded={onSessionEnded} onSaved={onSaved} />
        )}
      </section>
      <section className="bg-card border border-border rounded-xl p-5">
        <h2 className="font-semibold text-foreground mb-4">Trocar senha</h2>
        <PasswordForm onChanged={() => onSessionEnded('Senha alterada. Entre com a nova senha.')} />
      </section>
    </div>
  )
}
