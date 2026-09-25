import { useState } from 'react'
import type { ClientQuestion } from '../../types'
import { Button, Avatar, Textarea } from '../../components/ui'

interface ClientQuestionsProps {
  questions: ClientQuestion[]
  onAnswer: (id: string, answer: string) => void
}

export default function ClientQuestions({ questions, onAnswer }: ClientQuestionsProps) {
  const [filter, setFilter] = useState<'todos' | 'pendente' | 'respondido'>('todos')
  const [expandedId, setExpandedId] = useState<string | null>(null)
  const [answerText, setAnswerText] = useState<Record<string, string>>({})

  const filtered =
    filter === 'todos' ? questions : questions.filter((q) => q.status === filter)

  const pendingCount = questions.filter((q) => q.status === 'pendente').length

  const formatDate = (iso: string) =>
    new Date(iso).toLocaleDateString('pt-BR', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    })

  const handleAnswer = (id: string) => {
    const text = answerText[id]?.trim()
    if (!text) return
    onAnswer(id, text)
    setAnswerText((p) => ({ ...p, [id]: '' }))
    setExpandedId(null)
  }

  return (
    <div className="p-4 md:p-6 max-w-3xl mx-auto">
      <div className="mb-6">
        <h1
          className="text-2xl font-semibold text-foreground"
          style={{ fontFamily: 'var(--font-display)' }}
        >
          Dúvidas das Clientes
        </h1>
        {pendingCount > 0 && (
          <p className="text-sm text-muted-foreground mt-0.5">
            <span className="text-primary font-medium">
              {pendingCount} dúvida{pendingCount > 1 ? 's' : ''}
            </span>{' '}
            aguardando resposta
          </p>
        )}
      </div>

      {/* Filter tabs */}
      <div className="flex gap-1 bg-muted rounded-lg p-1 mb-6 w-fit">
        {(['todos', 'pendente', 'respondido'] as const).map((f) => (
          <button
            key={f}
            onClick={() => setFilter(f)}
            className={`px-4 py-2 rounded-md text-sm font-medium transition-colors flex items-center gap-1.5 ${
              filter === f
                ? 'bg-card text-foreground shadow-sm'
                : 'text-muted-foreground hover:text-foreground'
            }`}
          >
            {f === 'todos' ? 'Todos' : f === 'pendente' ? 'Pendentes' : 'Respondidos'}
            {f === 'pendente' && pendingCount > 0 && (
              <span className="size-4 bg-primary text-primary-foreground text-xs rounded-full flex items-center justify-center leading-none">
                {pendingCount}
              </span>
            )}
          </button>
        ))}
      </div>

      {filtered.length === 0 ? (
        <div className="text-center py-16">
          <div className="text-4xl mb-3 opacity-50">💬</div>
          <div className="font-medium text-foreground">Nenhuma dúvida aqui</div>
          <div className="text-sm text-muted-foreground mt-1">
            {filter === 'pendente'
              ? 'Todas as dúvidas foram respondidas!'
              : 'Nenhuma dúvida registrada ainda.'}
          </div>
        </div>
      ) : (
        <div className="space-y-3">
          {[...filtered]
            .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
            .map((q) => (
              <div key={q.id} className="bg-card border border-border rounded-xl overflow-hidden">
                <div className="p-4">
                  <div className="flex items-start gap-3">
                    <Avatar name={q.clientName} size="sm" />
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="font-medium text-foreground text-sm">
                          {q.clientName}
                        </span>
                        <span className="text-xs text-muted-foreground">{q.clientPhone}</span>
                        <span
                          className={`ml-auto text-xs px-2 py-0.5 rounded-full font-medium shrink-0 ${
                            q.status === 'pendente'
                              ? 'bg-warning/15 text-warning-foreground'
                              : 'bg-success/10 text-success'
                          }`}
                        >
                          {q.status === 'pendente' ? 'Pendente' : 'Respondido'}
                        </span>
                      </div>
                      <div className="text-xs text-muted-foreground mt-0.5">
                        {formatDate(q.createdAt)}
                      </div>
                    </div>
                  </div>

                  <div className="mt-3 ml-11">
                    <p className="text-sm text-foreground leading-relaxed">{q.question}</p>

                    {q.answer && (
                      <div className="mt-3 pl-3 border-l-2 border-primary/30">
                        <div className="text-xs text-muted-foreground mb-1 font-medium">
                          Resposta do salão:
                        </div>
                        <p className="text-sm text-foreground leading-relaxed">{q.answer}</p>
                      </div>
                    )}

                    {q.status === 'pendente' && (
                      <div className="mt-3">
                        {expandedId === q.id ? (
                          <div className="space-y-2">
                            <Textarea
                              placeholder="Digite sua resposta para a cliente..."
                              rows={3}
                              value={answerText[q.id] || ''}
                              onChange={(e) =>
                                setAnswerText((p) => ({ ...p, [q.id]: e.target.value }))
                              }
                            />
                            <div className="flex gap-2">
                              <Button
                                size="sm"
                                onClick={() => handleAnswer(q.id)}
                                disabled={!answerText[q.id]?.trim()}
                              >
                                Enviar resposta
                              </Button>
                              <Button
                                size="sm"
                                variant="ghost"
                                onClick={() => setExpandedId(null)}
                              >
                                Cancelar
                              </Button>
                            </div>
                          </div>
                        ) : (
                          <button
                            onClick={() => setExpandedId(q.id)}
                            className="text-sm text-primary hover:underline font-medium"
                          >
                            Responder →
                          </button>
                        )}
                      </div>
                    )}
                  </div>
                </div>
              </div>
            ))}
        </div>
      )}
    </div>
  )
}
