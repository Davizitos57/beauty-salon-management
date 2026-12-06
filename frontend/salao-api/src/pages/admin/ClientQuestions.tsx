import { useState } from 'react'
import type { QuestionItem } from '@/interfaces/Question'
import { useAnswerQuestion } from '@/hooks/useAnswerQuestion'
import { getApiErrorMessage } from '@/utils/apiError'
import { formatPhone } from '@/utils/phone'
import { Button, Avatar, Textarea } from '../../components/ui'

interface ClientQuestionsProps {
  questions: QuestionItem[]
  loading: boolean
  loadError: boolean
  onRetry: () => void
}

type Feedback = {
  type: 'success' | 'warning' | 'error'
  message: string
}

export default function ClientQuestions({
  questions,
  loading,
  loadError,
  onRetry,
}: ClientQuestionsProps) {
  const [filter, setFilter] = useState<
    'todos' | 'pendente' | 'respondido'
  >('todos')

  const [expandedId, setExpandedId] = useState<string | null>(null)
  const [answerText, setAnswerText] = useState<Record<string, string>>({})
  const [feedback, setFeedback] = useState<Feedback | null>(null)

  const {
    mutateAsync: answerQuestion,
    isPending: submitting,
  } = useAnswerQuestion()

  const filtered = questions.filter((q) => {
    if (filter === 'pendente') return q.status === 'PENDING'
    if (filter === 'respondido') return q.status === 'ANSWERED'

    return true
  })

  const pendingCount = questions.filter(
    (q) => q.status === 'PENDING',
  ).length

  const formatDate = (date: string) =>
    new Date(`${date}T00:00:00`).toLocaleDateString('pt-BR', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    })

  const handleAnswer = async (question: QuestionItem) => {
    if (submitting) return

    const text = answerText[question.id]?.trim()

    if (!text || text.length > 255) return

    setFeedback(null)

    try {
      const response = await answerQuestion({
        id: question.id,
        request: {
          resposta: text,
        },
      })

      const rawPhone = response.contactPhone || question.contactPhone || question.client?.cellphoneNumber
      const phone = rawPhone ? formatPhone(rawPhone) : 'não informado'

      switch (response.notificationStatus) {
        case 'SENT':
          setFeedback({
            type: 'success',
            message: 'Resposta registrada e e-mail enviado com sucesso!',
          })
          break

        case 'NO_EMAIL':
          setFeedback({
            type: 'warning',
            message: `Resposta registrada. O(A) cliente não informou um e-mail. Entre em contato pelo telefone ou WhatsApp: ${phone}.`,
          })
          break

        case 'ERROR':
          setFeedback({
            type: 'warning',
            message: `Resposta registrada, mas não foi possível enviar o e-mail. Entre em contato manualmente pelo telefone ou WhatsApp: ${phone}.`,
          })
          break
      }

      setAnswerText((p) => ({
        ...p,
        [question.id]: '',
      }))

      setExpandedId(null)
    }
    catch (error) {
      setFeedback({
        type: 'error',
        message: getApiErrorMessage(
          error,
          'Não foi possível confirmar o registro da resposta. Verifique a situação da dúvida antes de tentar novamente.',
        ),
      })
    }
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

      {/* Feedback */}
      {feedback && (
        <div
          role={feedback.type === 'error' ? 'alert' : 'status'}
          className={`mb-6 rounded-lg border p-4 text-sm ${
            feedback.type === 'success' ? 'border-success/20 bg-success/10 text-success' : feedback.type === 'warning'
                ? 'border-warning/20 bg-warning/10 text-warning-foreground' : 'border-destructive/20 bg-destructive/10 text-destructive'}`}
        >
          <div className="flex items-start justify-between gap-3">
            <p>{feedback.message}</p>

            <button
              type="button"
              aria-label="Fechar mensagem"
              className="font-medium shrink-0"
              onClick={() => setFeedback(null)}
            >
              ×
            </button>
          </div>
        </div>
      )}

      {/* Filter tabs */}
      <div className="flex gap-1 bg-muted rounded-lg p-1 mb-6 w-fit">
        {(['todos', 'pendente', 'respondido'] as const).map((f) => (
          <button
            key={f}
            onClick={() => setFilter(f)}
            className={`px-4 py-2 rounded-md text-sm font-medium transition-colors flex items-center gap-1.5 ${
              filter === f ? 'bg-card text-foreground shadow-sm' : 'text-muted-foreground hover:text-foreground'
            }`}
          >
            {f === 'todos' ? 'Todos' : f === 'pendente' ? 'Pendentes' : 'Respondidos'}
            {f === 'pendente' && pendingCount > 0 && (
              <span className="min-w-4 px-1 h-4 bg-primary text-primary-foreground text-xs rounded-full flex items-center justify-center leading-none">
                {pendingCount}
              </span>
            )}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="text-center py-16">
          <p className="text-sm text-muted-foreground">
            Carregando dúvidas...
          </p>
        </div>
      ) : loadError ? (
        <div className="text-center py-16">
          <p className="text-sm text-destructive mb-4">
            Não foi possível carregar as dúvidas.
          </p>

          <Button variant="outline" onClick={onRetry}>
            Tentar novamente
          </Button>
        </div>
      ) : filtered.length === 0 ? (
        <div className="text-center py-16">
          <div className="text-4xl mb-3 opacity-50">💬</div>

          <div className="font-medium text-foreground">
            Nenhuma dúvida aqui
          </div>

          <div className="text-sm text-muted-foreground mt-1">
            {filter === 'pendente' ? 'Todas as dúvidas foram respondidas!' : 'Nenhuma dúvida registrada ainda.'}
          </div>
        </div>
      ) : (
        <div className="space-y-3">
          {[...filtered]
            .sort((a, b) => b.dataEnvio.localeCompare(a.dataEnvio))
            .map((q) => {
              const name = q.contactName || q.client?.name || 'Cliente não identificado'

              const rawPhone = q.contactPhone || q.client?.cellphoneNumber
              const phone = rawPhone ? formatPhone(rawPhone) : 'Telefone não informado'

              return (
                <div
                  key={q.id}
                  className="bg-card border border-border rounded-xl overflow-hidden"
                >
                  <div className="p-4">
                    <div className="flex items-start gap-3">
                      <Avatar name={name} size="sm" />

                      <div className="flex-1 min-w-0">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="font-medium text-foreground text-sm">
                            {name}
                          </span>

                          <span className="text-xs text-muted-foreground">
                            {phone}
                          </span>

                          <span
                            className={`ml-auto text-xs px-2 py-0.5 rounded-full font-medium shrink-0 ${
                              q.status === 'PENDING' ? 'bg-warning/15 text-warning-foreground' : 'bg-success/10 text-success'
                            }`}
                          >
                            {q.status === 'PENDING' ? 'Pendente' : 'Respondido'}
                          </span>
                        </div>

                        <div className="text-xs text-muted-foreground mt-0.5 break-all">
                          {q.contactEmail || 'E-mail não informado'}
                        </div>

                        <div className="text-xs text-muted-foreground mt-0.5">
                          {formatDate(q.dataEnvio)}
                        </div>
                      </div>
                    </div>

                    <div className="mt-3 ml-11">
                      <p className="text-sm text-foreground leading-relaxed break-words whitespace-pre-wrap">
                        {q.pergunta}
                      </p>

                      {q.resposta && (
                        <div className="mt-3 pl-3 border-l-2 border-primary/30">
                          <div className="text-xs text-muted-foreground mb-1 font-medium">
                            Resposta do salão:
                          </div>

                          <p className="text-sm text-foreground leading-relaxed break-words whitespace-pre-wrap">
                            {q.resposta}
                          </p>

                          {q.dataResposta && (
                            <div className="text-xs text-muted-foreground mt-2">
                              Respondido em {formatDate(q.dataResposta)}
                            </div>
                          )}
                        </div>
                      )}

                      {q.status === 'PENDING' && (
                        <div className="mt-3">
                          {expandedId === q.id ? (
                            <div className="space-y-2">
                              <Textarea
                                placeholder="Digite sua resposta para o cliente..."
                                rows={3}
                                maxLength={255}
                                disabled={submitting}
                                value={answerText[q.id] || ''}
                                onChange={(e) =>
                                  setAnswerText((p) => ({
                                    ...p,
                                    [q.id]: e.target.value,
                                  }))
                                }
                              />

                              <p className="text-xs text-muted-foreground text-right">
                                {(answerText[q.id] || '').length}/255 caracteres
                              </p>

                              <p className="text-xs text-muted-foreground">
                                {q.contactEmail ? 'A resposta será registrada e o sistema tentará enviá-la por e-mail.' : 'Não foi informado um e-mail para esta dúvida. O contato deverá ser realizado manualmente pelo telefone ou WhatsApp.'}
                              </p>

                              <div className="flex gap-2">
                                <Button
                                  size="sm"
                                  loading={submitting}
                                  disabled={
                                    submitting || !answerText[q.id]?.trim()
                                  }
                                  onClick={() => void handleAnswer(q)}
                                >
                                  {q.contactEmail ? 'Enviar resposta' : 'Registrar resposta'}
                                </Button>

                                <Button
                                  size="sm"
                                  variant="ghost"
                                  disabled={submitting}
                                  onClick={() => setExpandedId(null)}
                                >
                                  Cancelar
                                </Button>
                              </div>
                            </div>
                          ) : (
                            <button
                              disabled={submitting}
                              onClick={() => setExpandedId(q.id)}
                              className="text-sm text-primary hover:underline font-medium disabled:opacity-50"
                            >
                              Responder →
                            </button>
                          )}
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              )
            })}
        </div>
      )}
    </div>
  )
}