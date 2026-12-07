import { describe, it, expect } from 'vitest'
import { formatPhone, onlyDigits } from './phone'

describe('phone', () => {
  it('onlyDigits remove a máscara', () => {
    expect(onlyDigits('(31) 99999-0000')).toBe('31999990000')
  })

  it.each([
    ['3', '3'],
    ['31', '(31) '],
    ['319999', '(31) 9999'],
    ['31999990000', '(31) 99999-0000'],
    ['3199999000099', '(31) 99999-0000'],
  ])('formatPhone(%s) = %s', (input, expected) => {
    expect(formatPhone(input)).toBe(expected)
  })
})
