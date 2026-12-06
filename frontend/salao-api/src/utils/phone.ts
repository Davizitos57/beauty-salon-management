/** Remove todos os caracteres que não sejam dígitos. */
export function onlyDigits(value: string): string {
  return value.replace(/\D/g, '')
}

/** Formata telefones fixos e celulares com DDD. */
export function formatPhone(value: string): string {
  const digits = onlyDigits(value).slice(0, 11)

  if (digits.length <= 2) {
    return digits ? `(${digits}` : ''
  }

  if (digits.length <= 6) {
    return `(${digits.slice(0, 2)}) ${digits.slice(2)}`
  }

  const split = digits.length === 11 ? 7 : 6

  return `(${digits.slice(0, 2)}) ${digits.slice(2, split)}-${digits.slice(split)}`
}