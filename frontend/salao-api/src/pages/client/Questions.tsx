import { useState } from 'react'
import type { ClientQuestion } from '../../types'
import { Button, Input, Textarea } from '../../components/ui'

const FAQS = [
  {
    q: 'Posso cancelar ou reagendar meu agendamento?',
    a: 'Sim! Entre em contato pelo WhatsApp ou telefone com pelo menos 2 horas de antecedência para cancelamentos e reagendamentos sem cobrança adicional.',
  },
  {
    q: 'Precisa lavar o cabelo antes de vir?',
    a: 'Para colorações, não é necessário lavar o cabelo antes. Para cortes, recomendamos vir com o cabelo limpo para um melhor resultado.',
  },
  {
    q: 'Vocês têm estacionamento próximo?',
    a: 'Temos vagas nas ruas próximas ao salão e acesso fácil por transporte público — a 5 minutos da estação Vila Madalena.',
  },
  {
    q: 'Quais formas de pagamento aceitam?',
    a: 'Aceitamos dinheiro, PIX, cartões de débito e crédito (parcelamento em até 3x sem juros em compras acima de R$ 100).',
  },
  {
    q: 'Quanto tempo antes devo chegar?',
    a: 'Recomendamos chegar com 5 a 10 minutos de antecedência para garantir que seu horário comece pontualmente.',
  },
  {
    q: 'Os produtos usados são de qualidade profissional?',
    a: 'Sim! Trabalhamos exclusivamente com marcas profissionais renomadas para garantir o melhor resultado e a saúde dos seus cabelos e unhas.',
  },
]

interface QuestionsProps {
  onSubmit: (question: ClientQuestion) => void
}

export default function Questions({ onSubmit }: QuestionsProps) {
  const [openFaq, setOpenFaq] = useState<number | null>(null)
  const [form, setForm] = useState({ name: '', phone: '', question: '' })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [submitted, setSubmitted] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  const validate = () => {
    const errs: Record<string, string> = {}
    if (!form.name.trim()) errs.name = 'Nome é obrigatório'
    if (!form.phone.trim()) errs.phone = 'Telefone é obrigatório'
    if (!form.question.trim()) errs.question = 'Por favor, escreva sua dúvida'
    setErrors(errs)
    return Object.keys(errs).length === 0
  }

  const handleSubmit = async () => {
    if (!validate()) return
    setSubmitting(true)
    await new Promise((r) => setTimeout(r, 800))

    onSubmit({
      id: `q${Date.now()}`,
      clientName: form.name,
      clientPhone: form.phone,
      question: form.question,
      createdAt: new Date().toISOString(),
      status: 'pendente',
    })

    setSubmitted(true)
    setSubmitting(false)
  }

  return (
    <div className="max-w-3xl mx-auto px-4 py-10">
      <div className="mb-10">
        <div className="text-xs font-medium text-primary uppercase tracking-widest mb-2">Dúvidas</div>
        <h1
          className="text-3xl font-semibold text-foreground mb-2"
          style={{ fontFamily: 'var(--font-display)' }}
        >
          Perguntas Frequentes
        </h1>
        <p className="text-muted-foreground">
          Não encontrou o que procurava? Envie sua dúvida e respondemos em até 24 horas.
        </p>
      </div>

      {/* Accordion FAQ */}
      <div className="space-y-2 mb-12">
        {FAQS.map(({ q, a }, i) => (
          <div key={i} className="border border-border rounded-xl overflow-hidden bg-card">
            <button
              className="w-full text-left px-5 py-4 flex items-center justify-between gap-4 hover:bg-muted/50 transition-colors"
              onClick={() => setOpenFaq(openFaq === i ? null : i)}
            >
              <span className="font-medium text-foreground text-sm">{q}</span>
              <svg
                className={`size-5 shrink-0 text-muted-foreground transition-transform duration-200 ${openFaq === i ? 'rotate-180' : ''}`}
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 9l-7 7-7-7" />
              </svg>
            </button>
            {openFaq === i && (
              <div className="px-5 pb-5 text-sm text-muted-foreground leading-relaxed border-t border-border pt-4">
                {a}
              </div>
            )}
          </div>
        ))}
      </div>

      {/* Contact form */}
      <div className="bg-card border border-border rounded-xl p-6 md:p-8">
        {submitted ? (
          <div className="text-center py-6">
            <div className="size-14 bg-success/10 rounded-full flex items-center justify-center mx-auto mb-4">
              <svg
                className="size-7 text-success"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={1.5}
                  d="M9 12.75L11.25 15 15 9.75M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
                />
              </svg>
            </div>
            <h3
              className="text-xl font-semibold text-foreground mb-2"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              Dúvida enviada!
            </h3>
            <p className="text-muted-foreground text-sm mb-6">
              Respondemos em até 24 horas pelo WhatsApp ou telefone informado.
            </p>
            <Button
              variant="outline"
              onClick={() => {
                setSubmitted(false)
                setForm({ name: '', phone: '', question: '' })
              }}
            >
              Enviar outra dúvida
            </Button>
          </div>
        ) : (
          <>
            <h2
              className="text-xl font-semibold text-foreground mb-1"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              Envie sua dúvida
            </h2>
            <p className="text-sm text-muted-foreground mb-6">Respondemos em até 24 horas.</p>

            <div className="space-y-4">
              <Input
                label="Seu nome"
                placeholder="Ana Luíza"
                required
                value={form.name}
                onChange={(e) => {
                  setForm((p) => ({ ...p, name: e.target.value }))
                  if (errors.name) setErrors((p) => ({ ...p, name: '' }))
                }}
                error={errors.name}
              />
              <Input
                label="Telefone / WhatsApp"
                placeholder="(11) 99999-9999"
                required
                value={form.phone}
                onChange={(e) => {
                  setForm((p) => ({ ...p, phone: e.target.value }))
                  if (errors.phone) setErrors((p) => ({ ...p, phone: '' }))
                }}
                error={errors.phone}
                inputMode="tel"
              />
              <Textarea
                label="Sua dúvida"
                placeholder="Ex: Qual é a duração do procedimento de mechas? Tenho o cabelo comprido..."
                required
                rows={4}
                value={form.question}
                onChange={(e) => {
                  setForm((p) => ({ ...p, question: e.target.value }))
                  if (errors.question) setErrors((p) => ({ ...p, question: '' }))
                }}
                error={errors.question}
              />
              <Button size="lg" className="w-full" loading={submitting} onClick={handleSubmit}>
                Enviar Dúvida
              </Button>
            </div>
          </>
        )}
      </div>
    </div>
  )
}
