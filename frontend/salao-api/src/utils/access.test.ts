import { describe, expect, it } from 'vitest'
import { allowedViews, resolveView } from './access'

describe('acesso por perfil', () => {
  it('profissional vê agenda, dúvidas e colegas, sem a gestão de serviços', () => {
    expect(allowedViews('PROFESSIONAL')).toEqual([
      'admin-dashboard',
      'admin-schedule',
      'admin-questions',
      'admin-reviews',
      'admin-professionals',
      'admin-my-data',
      'admin-my-schedule',
    ])
  })

  it('admin cadastrada como profissional ganha meus dados e meu expediente', () => {
    expect(allowedViews('ADMIN', true)).toEqual(
      expect.arrayContaining(['admin-professionals', 'admin-my-data', 'admin-my-schedule']),
    )
    expect(allowedViews('ADMIN', false)).not.toContain('admin-my-data')
  })

  it('admin não tem a tela de expediente pessoal', () => {
    expect(allowedViews('ADMIN')).not.toContain('admin-my-schedule')
    expect(allowedViews('ADMIN')).toContain('admin-manage-services')
  })

  it('troca tela não permitida pelo dashboard', () => {
    expect(resolveView('admin-manage-services', 'PROFESSIONAL')).toBe('admin-dashboard')
    expect(resolveView('admin-schedule', 'PROFESSIONAL')).toBe('admin-schedule')
  })
})
