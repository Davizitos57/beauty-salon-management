import { useState } from 'react'
import { useCreateQuestion } from '@/hooks/useCreateQuestion'
import { getApiErrorMessage } from '@/utils/apiError'
import { Button, Input, Textarea } from '../../components/ui'
import { formatPhone, onlyDigits } from '@/utils/phone'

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

export default function Questions() {
  const [openFaq, setOpenFaq] = useState<number | null>(null)

  const [form, setForm] = useState({
    name: '',
    phone: '',
    email: '',
    question: '',
  })

  const [errors, setErrors] = useState<Record<string, string>>({})
  const [submitted, setSubmitted] = useState(false)
  const [submitError, setSubmitError] = useState('')

  const {
    mutateAsync: createQuestion,
    isPending: submitting,
  } = useCreateQuestion()

  const validate = () => {
    const errs: Record<string, string> = {}

    const name = form.name.trim()
    const phone = form.phone.trim()
    const email = form.email.trim()
    const question = form.question.trim()

    const phoneRegex =
      /^(?:\([0-9]{2}\)|[0-9]{2}) ?[0-9]{4,5}-?[0-9]{4}$/

    if (!name) {
      errs.name = 'Nome é obrigatório'
    }
    else if (name.length > 120) {
      errs.name = 'O nome deve possuir até 120 caracteres'
    }

    if (!phone) {
      errs.phone = 'Telefone é obrigatório'
    }
    else if (!phoneRegex.test(phone)) {
      errs.phone = 'Informe um telefone válido com DDD'
    }

    if (email.length > 150) {
      errs.email = 'O e-mail deve possuir até 150 caracteres'
    }
    else if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      errs.email = 'Informe um e-mail válido'
    }

    if (!question) {
      errs.question = 'Por favor, escreva sua dúvida'
    }
    else if (question.length > 255) {
      errs.question = 'A dúvida deve possuir até 255 caracteres'
    }

    setErrors(errs)

    return Object.keys(errs).length === 0
  }

  const handleSubmit = async () => {
    if (submitting) return

    setSubmitError('')

    if (!validate()) return

    try {
      await createQuestion({
        name: form.name.trim(),
        cellphoneNumber: onlyDigits(form.phone),
        email: form.email.trim() || null,
        pergunta: form.question.trim(),
      })

      setSubmitted(true)
    }
    catch (error) {
      setSubmitError(
        getApiErrorMessage(
          error,
          'Não foi possível confirmar o envio da dúvida. Tente novamente mais tarde.',
        ),
      )
    }
  }

  const resetForm = () => {
    setForm({
      name: '',
      phone: '',
      email: '',
      question: '',
    })

    setErrors({})
    setSubmitError('')
    setSubmitted(false)
  }

  return (
    <div className="max-w-3xl mx-auto px-4 py-10">
      <div className="mb-10">
        <div className="text-xs font-medium text-primary uppercase tracking-widest mb-2">
          Dúvidas
        </div>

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
          <div
            key={i}
            className="border border-border rounded-xl overflow-hidden bg-card"
          >
            <button
              className="w-full text-left px-5 py-4 flex items-center justify-between gap-4 hover:bg-muted/50 transition-colors"
              onClick={() => setOpenFaq(openFaq === i ? null : i)}
            >
              <span className="font-medium text-foreground text-sm">
                {q}
              </span>

              <svg
                className={`size-5 shrink-0 text-muted-foreground transition-transform duration-200 ${
                  openFaq === i ? 'rotate-180' : ''
                }`}
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={2}
                  d="M19 9l-7 7-7-7"
                />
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
              {form.email.trim()
                ? 'Sua dúvida foi registrada. Você poderá receber a resposta pelo e-mail informado.'
                : 'Sua dúvida foi registrada. O salão entrará em contato pelo telefone ou WhatsApp informado.'}
            </p>

            <Button
              variant="outline"
              onClick={resetForm}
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

            <p className="text-sm text-muted-foreground mb-6">
              Respondemos em até 24 horas.
            </p>

            <div className="space-y-4">
              <Input
                label="Seu nome"
                placeholder="Ana Luíza"
                required
                maxLength={120}
                disabled={submitting}
                value={form.name}
                onChange={(e) => {
                  setForm((p) => ({
                    ...p,
                    name: e.target.value,
                  }))

                  if (errors.name) {
                    setErrors((p) => ({
                      ...p,
                      name: '',
                    }))
                  }
                }}
                error={errors.name}
              />

              <Input
                label="Telefone / WhatsApp"
                placeholder="(31) 99999-9999"
                required
                maxLength={15}
                disabled={submitting}
                value={form.phone}
                onChange={(e) => {
                  setForm((p) => ({
                    ...p,
                    phone: formatPhone(e.target.value),
                  }))

                  if (errors.phone) {
                    setErrors((p) => ({
                      ...p,
                      phone: '',
                    }))
                  }
                }}
                error={errors.phone}
                type="tel"
                inputMode="tel"
              />

              <div>
                <Input
                  label="E-mail (opcional)"
                  placeholder="seuemail@exemplo.com"
                  type="email"
                  maxLength={150}
                  disabled={submitting}
                  value={form.email}
                  onChange={(e) => {
                    setForm((p) => ({
                      ...p,
                      email: e.target.value,
                    }))

                    if (errors.email) {
                      setErrors((p) => ({
                        ...p,
                        email: '',
                      }))
                    }
                  }}
                  error={errors.email}
                />

                <p className="text-xs text-muted-foreground mt-1">
                  Informe seu e-mail para receber a resposta automaticamente.
                </p>
              </div>

              <div>
                <Textarea
                  label="Sua dúvida"
                  placeholder="Ex: Qual é a duração do procedimento de mechas? Tenho o cabelo comprido..."
                  required
                  rows={4}
                  maxLength={255}
                  disabled={submitting}
                  value={form.question}
                  onChange={(e) => {
                    setForm((p) => ({
                      ...p,
                      question: e.target.value,
                    }))

                    if (errors.question) {
                      setErrors((p) => ({
                        ...p,
                        question: '',
                      }))
                    }
                  }}
                  error={errors.question}
                />

                <p className="text-xs text-muted-foreground text-right mt-1">
                  {form.question.length}/255 caracteres
                </p>
              </div>

              {submitError && (
                <div
                  role="alert"
                  className="rounded-lg border border-destructive/20 bg-destructive/10 p-3 text-sm text-destructive"
                >
                  {submitError}
                </div>
              )}

              <Button
                size="lg"
                className="w-full"
                loading={submitting}
                disabled={submitting}
                onClick={handleSubmit}
              >
                Enviar Dúvida
              </Button>
            </div>
          </>
        )}
      </div>
    </div>
  )
}