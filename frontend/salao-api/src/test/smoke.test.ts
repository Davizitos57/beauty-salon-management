import { expect, it } from 'vitest'

it('jsdom e jest-dom disponíveis', () => {
  const el = document.createElement('div')
  document.body.appendChild(el)
  expect(el).toBeInTheDocument()
})
