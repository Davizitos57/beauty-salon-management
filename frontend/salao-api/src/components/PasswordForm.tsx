import { useState } from 'react'
import { Button } from './ui'
import PasswordInput from './PasswordInput'
import { changeOwnPassword } from '@/services/professionals'
import { getApiErrorMessage } from '@/utils/apiError'

export default function PasswordForm({ onChanged, fullWidthButton = false }: {
  onChanged: () => void
  fullWidthButton?: boolean
}) {
  const [current, setCurrent] = useState('')
  const [next, setNext] = useState('')
  const [repeated, setRepeated] = useState('')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    if (next !== repeated) {
      setError('As senhas novas não são iguais.')
      return
    }
    setSaving(true)
    setError('')
    try {
      await changeOwnPassword(current, next)
      onChanged()
    } catch (failure) {
      setError(getApiErrorMessage(failure, 'Não foi possível trocar a senha.'))
      setSaving(false)
    }
  }

  return (
    <form onSubmit={submit} className="space-y-4">
      <PasswordInput label="Senha atual" required autoComplete="current-password"
        value={current} onChange={(e) => setCurrent(e.target.value)} />
      <PasswordInput label="Nova senha" required autoComplete="new-password"
        hint="No mínimo 8 caracteres." value={next} onChange={(e) => setNext(e.target.value)} />
      <PasswordInput label="Repita a nova senha" required autoComplete="new-password"
        value={repeated} onChange={(e) => setRepeated(e.target.value)} />
      {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
      <Button type="submit" className={fullWidthButton ? 'w-full' : ''} loading={saving}>Salvar nova senha</Button>
    </form>
  )
}
