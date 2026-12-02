import { useState } from 'react'
import { Button, Input } from '../../components/ui'
import { Eye, EyeOff } from 'lucide-react'

interface LoginProps {
  onLogin: (username: string, password: string) => Promise<boolean>
  onBack: () => void
}

export default function Login({ onLogin, onBack }: LoginProps) {
  const [showPassword, setShowPassword] = useState(false)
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
          <p className="text-muted-foreground text-sm mt-1">Área Administrativa</p>
        </div>

        <div className="bg-card border border-border rounded-2xl p-8 shadow-sm">
          <form onSubmit={handleSubmit} className="space-y-4">
            <Input
              label="Usuário"
              placeholder="Usuário administrativo"
              required
              value={username}
              onChange={(e) => {
                setUsername(e.target.value)
                setError('')
              }}
            />
            <div className="relative">
              <Input
                label="Senha"
                type={showPassword ? 'text' : 'password'}
                placeholder="••••••••"
                required
                value={password}
                onChange={(e) => {
                  setPassword(e.target.value)
                  setError('')
                }}
                error={error}
                autoFocus
                className="pr-12"
              />

              <button
                type="button"
                onClick={() => setShowPassword((prev) => !prev)}
                aria-label={showPassword ? 'Ocultar senha' : 'Mostrar senha'}
                title={showPassword ? 'Ocultar senha' : 'Mostrar senha'}
                aria-pressed={showPassword}
                className="
                  absolute right-3 top-[43px] -translate-y-1/2
                  flex h-8 w-8 items-center justify-center
                  rounded-md border-0 bg-transparent p-0 shadow-none
                  text-muted-foreground transition-colors
                  hover:text-foreground
                  focus:outline-none
                  focus-visible:outline-2 focus-visible:outline-primary
                "
              >
                {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </div>
            <Button type="submit" size="lg" className="w-full mt-2" loading={loading}>
              Entrar
            </Button>
          </form>
        </div>
      </div>
    </div>
  )
}
