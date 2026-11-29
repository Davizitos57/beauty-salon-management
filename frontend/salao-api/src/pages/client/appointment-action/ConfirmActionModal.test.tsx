import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import ConfirmActionModal from './ConfirmActionModal'

function setup(props: Partial<React.ComponentProps<typeof ConfirmActionModal>> = {}) {
  const onConfirm = vi.fn()
  const onClose = vi.fn()
  const { unmount } = render(
    <ConfirmActionModal
      open
      title="Confirmar agendamento"
      description="Deseja confirmar?"
      confirmLabel="Confirmar presença"
      tone="primary"
      onConfirm={onConfirm}
      onClose={onClose}
      {...props}
    >
      <p>Resumo</p>
    </ConfirmActionModal>,
  )
  return { onConfirm, onClose, user: userEvent.setup(), unmount }
}

describe('ConfirmActionModal', () => {
  it('não renderiza quando open=false', () => {
    setup({ open: false })
    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('renderiza o diálogo com nome e foca o botão de confirmação (tom primary)', () => {
    setup()
    expect(screen.getByRole('dialog', { name: 'Confirmar agendamento' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Confirmar presença' })).toHaveFocus()
    expect(screen.getByText('Resumo')).toBeInTheDocument()
  })

  it('chama onConfirm e onClose pelos botões', async () => {
    const { onConfirm, onClose, user } = setup()
    await user.click(screen.getByRole('button', { name: 'Confirmar presença' }))
    expect(onConfirm).toHaveBeenCalledTimes(1)
    await user.click(screen.getByRole('button', { name: 'Voltar' }))
    expect(onClose).toHaveBeenCalledTimes(1)
  })

  it('Escape chama onClose', async () => {
    const { onClose, user } = setup()
    await user.keyboard('{Escape}')
    expect(onClose).toHaveBeenCalled()
  })

  it('clique no overlay chama onClose, mas no painel não', async () => {
    const { onClose, user } = setup()
    await user.click(screen.getByText('Resumo'))
    expect(onClose).not.toHaveBeenCalled()
    await user.click(screen.getByRole('dialog'))
    expect(onClose).toHaveBeenCalledTimes(1)
  })

  it('em loading desabilita botões e ignora Escape e overlay', async () => {
    const { onClose, user } = setup({ loading: true })
    expect(screen.getByRole('button', { name: 'Confirmar presença' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Voltar' })).toBeDisabled()
    await user.keyboard('{Escape}')
    await user.click(screen.getByRole('dialog'))
    expect(onClose).not.toHaveBeenCalled()
  })
  it('tom danger foca o botão de voltar', () => {
    setup({ tone: 'danger' })
    expect(screen.getByRole('button', { name: 'Voltar' })).toHaveFocus()
  })

  it('trava o scroll do body enquanto aberto e restaura ao desmontar', () => {
    document.body.style.overflow = 'scroll'
    const { unmount } = setup()
    expect(document.body.style.overflow).toBe('hidden')
    unmount()
    expect(document.body.style.overflow).toBe('scroll')
    document.body.style.overflow = ''
  })
})
