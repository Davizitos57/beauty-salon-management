import { useState, type ReactNode } from 'react'
import type { ClientView } from '../types'

interface ClientLayoutProps {
  children: ReactNode
  currentView: ClientView
  navigate: (view: ClientView) => void
  onAdminClick: () => void
}

function LogoMark({ size = 'sm' }: { size?: 'sm' | 'md' | 'lg' }) {
  const heights: Record<string, { container: string; image: string }> = {
    sm: { container: 'h-9', image: 'h-[66px]' },
    md: { container: 'h-14', image: 'h-[102px]' },
    lg: { container: 'h-24', image: 'h-[174px]' },
  }
  const { container, image } = heights[size]
  return (
    <div className={`${container} overflow-hidden flex-shrink-0`}>
      <img
        src="/logo-elisete.png"
        alt="Elisete Cabeleireiros"
        className={`${image} w-auto`}
        style={{ display: 'block' }}
      />
    </div>
  )
}

export default function ClientLayout({
  children,
  currentView,
  navigate,
  onAdminClick,
}: ClientLayoutProps) {
  const [menuOpen, setMenuOpen] = useState(false)

  const navLinks = [
    { label: 'Início', view: 'home' as ClientView },
    { label: 'Serviços', view: 'services' as ClientView },
    { label: 'Dúvidas', view: 'questions' as ClientView },
  ]

  return (
    <div className="min-h-full flex flex-col bg-background">
      {/* Top Nav */}
      <header className="sticky top-0 z-50 bg-card/80 backdrop-blur-md border-b border-border">
        <div className="max-w-6xl mx-auto px-4 h-16 flex items-center justify-between">
          <button onClick={() => navigate('home')} className="flex items-center" aria-label="Elisete Cabeleireiros — Início">
            <LogoMark size="sm" />
          </button>

          {/* Desktop nav */}
          <nav className="hidden md:flex items-center gap-1">
            {navLinks.map(({ label, view }) => (
              <button
                key={view}
                onClick={() => navigate(view)}
                className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                  currentView === view
                    ? 'bg-primary text-primary-foreground'
                    : 'text-foreground hover:bg-muted'
                }`}
              >
                {label}
              </button>
            ))}
            <div className="w-px h-5 bg-border mx-2" />
            <button
              onClick={() => navigate('booking')}
              className="btn-primary h-9 px-5 rounded-lg bg-primary text-primary-foreground text-sm font-medium transition-colors"
            >
              Agendar
            </button>
          </nav>

          {/* Mobile hamburger */}
          <button
            onClick={() => setMenuOpen(!menuOpen)}
            className="md:hidden size-10 flex items-center justify-center rounded-lg hover:bg-muted"
            aria-label={menuOpen ? 'Fechar menu' : 'Abrir menu'}
          >
            <svg className="size-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              {menuOpen ? (
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
              ) : (
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 12h16M4 18h16" />
              )}
            </svg>
          </button>
        </div>

        {/* Mobile menu */}
        {menuOpen && (
          <div className="md:hidden border-t border-border bg-card">
            <div className="max-w-6xl mx-auto px-4 py-3 flex flex-col gap-1">
              {navLinks.map(({ label, view }) => (
                <button
                  key={view}
                  onClick={() => {
                    navigate(view)
                    setMenuOpen(false)
                  }}
                  className={`w-full text-left px-4 py-2.5 rounded-lg text-sm font-medium transition-colors ${
                    currentView === view
                      ? 'bg-primary text-primary-foreground'
                      : 'text-foreground hover:bg-muted'
                  }`}
                >
                  {label}
                </button>
              ))}
              <button
                onClick={() => {
                  navigate('booking')
                  setMenuOpen(false)
                }}
                className="w-full text-left px-4 py-2.5 rounded-lg text-sm font-medium bg-primary text-primary-foreground mt-1"
              >
                Agendar Agora
              </button>
              <button
                onClick={() => {
                  onAdminClick()
                  setMenuOpen(false)
                }}
                className="w-full text-left px-4 py-2.5 rounded-lg text-xs font-medium text-muted-foreground hover:bg-muted mt-1"
              >
                Área Administrativa
              </button>
            </div>
          </div>
        )}
      </header>

      <main className="flex-1">{children}</main>

      {/* Footer */}
      <footer className="border-t border-border bg-card mt-16">
        <div className="max-w-6xl mx-auto px-4 py-10">
          <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
            <div>
              <div className="mb-3">
                <LogoMark size="md" />
              </div>
              <p className="text-sm text-muted-foreground">
                Realce sua beleza com cuidado e elegância. Atendimento personalizado para cada cliente.
              </p>
            </div>
            <div>
              <div className="font-semibold text-sm text-foreground mb-3">Contato</div>
              <div className="space-y-2 text-sm text-muted-foreground">
                <div className="flex items-center gap-2">
                  <svg className="size-4 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth={1.5}
                      d="M2.25 6.75c0 8.284 6.716 15 15 15h2.25a2.25 2.25 0 002.25-2.25v-1.372c0-.516-.351-.966-.852-1.091l-4.423-1.106c-.44-.11-.902.055-1.173.417l-.97 1.293c-.282.376-.769.542-1.21.38a12.035 12.035 0 01-7.143-7.143c-.162-.441.004-.928.38-1.21l1.293-.97c.363-.271.527-.734.417-1.173L6.963 3.102a1.125 1.125 0 00-1.091-.852H4.5A2.25 2.25 0 002.25 4.5v2.25z"
                    />
                  </svg>
                  (11) 98765-4321
                </div>
                <div className="flex items-center gap-2">
                  <svg className="size-4 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth={1.5}
                      d="M21.75 6.75v10.5a2.25 2.25 0 01-2.25 2.25h-15a2.25 2.25 0 01-2.25-2.25V6.75m19.5 0A2.25 2.25 0 0019.5 4.5h-15a2.25 2.25 0 00-2.25 2.25m19.5 0v.243a2.25 2.25 0 01-1.07 1.916l-7.5 4.615a2.25 2.25 0 01-2.36 0L3.32 8.91a2.25 2.25 0 01-1.07-1.916V6.75"
                    />
                  </svg>
                  contato@elisetecabeleireiros.com.br
                </div>
                <div className="flex items-center gap-2">
                  <svg className="size-4 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M15 10.5a3 3 0 11-6 0 3 3 0 016 0z" />
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M19.5 10.5c0 7.142-7.5 11.25-7.5 11.25S4.5 17.642 4.5 10.5a7.5 7.5 0 1115 0z" />
                  </svg>
                  Rua das Flores, 456 — Vila Madalena, SP
                </div>
              </div>
            </div>
            <div>
              <div className="font-semibold text-sm text-foreground mb-3">Horários</div>
              <div className="space-y-1 text-sm text-muted-foreground">
                <div>Seg – Sex: 9h às 19h</div>
                <div>Sábado: 8h às 18h</div>
                <div>Domingo: Fechado</div>
              </div>
            </div>
          </div>
          <div className="mt-8 pt-6 border-t border-border flex flex-col sm:flex-row items-center justify-between gap-3">
            <p className="text-xs text-muted-foreground">© 2026 Elisete Cabeleireiros. Todos os direitos reservados.</p>
            <button
              onClick={onAdminClick}
              className="text-xs text-muted-foreground hover:text-foreground transition-colors"
            >
              Área Administrativa
            </button>
          </div>
        </div>
      </footer>
    </div>
  )
}
