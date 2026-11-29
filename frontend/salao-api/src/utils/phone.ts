/** Só os dígitos, que é como o backend guarda e compara o celular. */
export function onlyDigits(value: string): string {
  return value.replace(/\D/g, '')
}

/** Máscara de exibição: (31) 99999-0000. */
export function formatPhone(value: string): string {
  const digits = onlyDigits(value).slice(0, 11)
  if (digits.length >= 7) return `(${digits.slice(0, 2)}) ${digits.slice(2, 7)}-${digits.slice(7)}`
  if (digits.length >= 2) return `(${digits.slice(0, 2)}) ${digits.slice(2)}`
  return digits
}
