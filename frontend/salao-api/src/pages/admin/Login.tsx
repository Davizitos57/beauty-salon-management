import { useState } from 'react'
import { Button, Input } from '../../components/ui'
import PasswordInput from '../../components/PasswordInput'

interface LoginProps {
  onLogin: (username: string, password: string) => Promise<boolean>
  onBack: () => void
  /** Aviso exibido acima do formulário, ex.: senha alterada */
  notice?: string
}

export default function Login({ onLogin, onBack, notice }: LoginProps) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()

    if (loading) return

    setLoading(true)
    setError('')

    try {
      const ok = await onLogin(username.trim(), password)
      if (!ok) {
        setError('Usuário ou senha inválidos, ou acesso não autorizado.')
      }
    }
    catch {
      setError('Não foi possível conectar ao servidor.')
    }
    finally {
      setLoading(false)
      setPassword('')
    }
  }

  return (
    <div className="relative min-h-full bg-secondary flex flex-col items-center justify-center px-4">
      <button
        onClick={onBack}
        className="absolute top-6 left-6 flex items-center gap-1.5 text-sm text-muted-foreground hover:text-foreground transition-colors"
      >
        <svg className="size-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path
            strokeLinecap="round"
            strokeLinejoin="round"
            strokeWidth={2}
            d="M10.5 19.5L3 12m0 0l7.5-7.5M3 12h18"
          />
        </svg>
        Voltar ao site
      </button>

      <div className="w-full max-w-sm">
        <div className="text-center mb-8">
          <div className="flex justify-center mb-4">
            <img
              src="/logo-elisete.png"
              alt="Elisete Cabeleireiros"
              className="w-64 max-w-full h-auto object-contain mx-auto"
            />
          </div>
          <p className="text-muted-foreground text-sm mt-1">Área restrita</p>
        </div>

        <div className="bg-card border border-border rounded-2xl p-8 shadow-sm">
          {notice && <p role="status" className="text-sm text-foreground mb-4">{notice}</p>}
          <form onSubmit={handleSubmit} className="space-y-4">
            <Input
              label="Usuário ou e-mail"
              placeholder="admin ou seu e-mail"
              required
              value={username}
              onChange={(e) => {
                setUsername(e.target.value)
                setError('')
              }}
            />
            <PasswordInput
              label="Senha"
              placeholder="••••••••"
              required
              value={password}
              onChange={(e) => {
                setPassword(e.target.value)
                setError('')
              }}
              error={error}
              autoFocus
            />
            <Button type="submit" size="lg" className="w-full mt-2" loading={loading}>
              Entrar
            </Button>
          </form>
        </div>
      </div>
    </div>
  )
}
