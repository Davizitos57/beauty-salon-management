import PasswordForm from '../../components/PasswordForm'
import { Button } from '../../components/ui'

/** Primeiro acesso (ou senha restaurada): nada é liberado antes da troca. */
export default function FirstAccess({ name, onChanged, onLogout }: {
  name: string
  onChanged: () => void
  onLogout: () => void
}) {
  return (
    <div className="min-h-screen bg-secondary flex items-center justify-center px-4">
      <div className="w-full max-w-sm bg-card border border-border rounded-2xl p-8 shadow-sm">
        <h1 className="text-2xl font-semibold text-foreground mb-2" style={{ fontFamily: 'var(--font-display)' }}>
          Crie sua senha
        </h1>
        <p className="text-sm text-muted-foreground mb-6">
          {name}, você está usando a senha padrão. Troque-a para acessar o painel.
        </p>
        <PasswordForm onChanged={onChanged} fullWidthButton />
        <Button variant="outline" className="w-full mt-3" onClick={onLogout}>Sair</Button>
      </div>
    </div>
  )
}
