import { useState } from 'react'
import { Button, Input } from '../../components/ui'

interface LoginProps {
  onLogin: (password: string) => boolean
  onBack: () => void
}

export default function Login({ onLogin, onBack }: LoginProps) {
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setLoading(true)
    setError('')
    await new Promise((r) => setTimeout(r, 600))
    const ok = onLogin(password)
    if (!ok) setError('Senha incorreta. Tente novamente.')
    setLoading(false)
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
          <div className="h-28 overflow-hidden inline-block mx-auto mb-2">
            <img
              src="/logo-elisete.png"
              alt="Elisete Cabeleireiros"
              className="h-[200px] w-auto mx-auto"
              style={{ display: 'block' }}
            />
          </div>
          <p className="text-muted-foreground text-sm mt-1">Área Administrativa</p>
        </div>

        <div className="bg-card border border-border rounded-2xl p-8 shadow-sm">
          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="space-y-1">
              <label className="text-sm font-medium text-foreground">Usuário</label>
              <div className="h-10 px-3 rounded-lg border border-border bg-muted text-sm text-muted-foreground flex items-center select-none">
                admin
              </div>
            </div>
            <Input
              label="Senha"
              type="password"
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
          <p className="text-xs text-muted-foreground text-center mt-5">
            Senha de demonstração:{' '}
            <code className="bg-muted px-1.5 py-0.5 rounded font-mono">admin123</code>
          </p>
        </div>
      </div>
    </div>
  )
}
