# Interface de confirmação/cancelamento pelo e-mail de lembrete — Plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Quando o cliente clica em "Confirmar" ou "Cancelar" no e-mail de lembrete, ele cai numa tela pública (sem login) que mostra o agendamento e abre automaticamente um modal pedindo a confirmação da ação; ao confirmar, a ação é executada no backend e o resultado é exibido.

**Architecture:** O app não usa roteador (as telas são trocadas por estado em `App.tsx`). Para não refatorar o app inteiro, `main.tsx` verifica `window.location.pathname` e, quando termina em `/agendamento/acao`, renderiza a nova página `AppointmentAction` em vez de `App`. A página lê `?token=` da URL, consulta `GET /appointments/actions/preview` (somente leitura) e só chama `POST /appointments/actions` depois que o usuário confirma no modal. As chamadas HTTP ficam num módulo de serviço; o estado assíncrono, em hooks do React Query; textos e formatação, num módulo puro testável.

**Tech Stack:** React 19, TypeScript 6, Vite 8, Tailwind 4, @tanstack/react-query 5, axios. Testes (novos): Vitest + jsdom + @testing-library/react + @testing-library/user-event + @testing-library/jest-dom.

**Spec:** pedido do usuário nesta sessão + contrato do backend na branch `feat/lembrete-email-confirmacao` (commits `0f56468`, `82bdf1c`, `df73c8a`). Resumo do contrato abaixo.

### Contrato do backend (fonte: `AppointmentActionController`, payloads `action/*`, `GlobalExceptionHandler`)

| Chamada | Sucesso | Erros |
|---|---|---|
| `GET /appointments/actions/preview?token=<t>` | 200 `AppointmentActionPreviewResponse` | 400 `code: MALFORMED \| BAD_SIGNATURE`; 410 `code: EXPIRED \| STALE` |
| `POST /appointments/actions` body `{ "token": "<t>" }` | 200 `AppointmentActionResponse` | os mesmos acima + 409 `code: ACTION_NOT_ALLOWED` |

Erros vêm como `ProblemDetail`: `{ status, title, detail, code }` — `detail` é a mensagem em português escrita pelo backend.

```ts
// JSON real produzido pelo Jackson
AppointmentActionPreviewResponse = {
  action: 'CONFIRM' | 'CANCEL',
  allowed: boolean,            // false quando o status atual não permite a ação
  status: 'SCHEDULED' | 'CONFIRMED' | 'CONCLUDED' | 'DENIED' | 'RESCHEDULED',
  reservationCode: string,     // "AGD-7K2M9P"
  clientName: string, serviceName: string, professionalName: string,
  date: string,                // "2026-11-27"  (LocalDate)
  startTime: string,           // "14:30:00"    (LocalTime)
  endTime: string,             // "15:30:00"
  expiresAt: string,           // "2026-11-27T02:30:00Z" (Instant)
}
AppointmentActionResponse = { action, status, reservationCode }
```

O link do e-mail é `${app.frontend-url}/agendamento/acao?token=<t>` (`AppointmentNotificationService.ACTION_PATH`).

## Global Constraints

- Diretório do frontend: `frontend/salao-api/` (todos os caminhos abaixo são relativos a ele).
- A rota é pública: nenhuma tela de login, nenhum dado pedido ao usuário além do clique de confirmação.
- A ação **nunca** é executada ao abrir a página; só no clique de confirmação do modal (o GET de preview é o único acesso automático, pois leitores de e-mail/antivírus abrem links).
- Caminho da rota: `/agendamento/acao`; parâmetro: `token`.
- Toda a interface em português do Brasil; reutilizar `Button`, `Card`, `Spinner` de `src/components/ui.tsx` e os tokens de cor do Tailwind já existentes (`primary`, `destructive`, `success`, `muted`…).
- Datas/horas vindas do backend são formatadas a partir da string, **sem** `new Date("2026-11-27")` (que interpreta como UTC e mostra o dia anterior no Brasil).
- Imports com alias `@/` e `import type` para tipos (o projeto usa `verbatimModuleSyntax`).
- Commits semânticos em português; não fazer push. Cada commit termina com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. **Duplo clique / clique repetido em "Confirmar"** → apenas um `POST`; botão em loading e desabilitado enquanto a requisição está pendente. (Teste na Task 5.)
2. **Página aberta por muito tempo e token expira antes do clique** → o `POST` retorna 410 `EXPIRED`; a tela troca para o estado de erro "link expirado", sem quebrar. (Teste na Task 5.)
3. **Status mudou entre o preview e o clique** (ex.: confirmado pelo outro link ou pelo salão) → 409 `ACTION_NOT_ALLOWED`; exibir a mensagem do backend e não mostrar "sucesso". (Teste na Task 5.)
4. **Data em fuso do Brasil** → `"2026-11-27"` deve aparecer como 27/11, nunca 26/11. (Teste na Task 2.)
5. **URL sem `token` ou com token vazio** → mostrar "link inválido" sem chamar a API. (Teste na Task 5.)

---

## Estrutura de arquivos

| Arquivo | Responsabilidade |
|---|---|
| `vitest.config.ts`, `src/test/setup.ts` (novos) | Configuração de testes (jsdom, alias `@`, jest-dom). |
| `src/interfaces/AppointmentAction.ts` (novo) | Tipos do contrato acima. |
| `src/services/appointmentActionApi.ts` (novo) | `fetchActionPreview`, `executeAction`, `getActionErrorCode`. |
| `src/pages/client/appointment-action/format.ts` (novo) | Funções puras: textos por ação, rótulo de status, mensagens de erro, formatação de data/hora. |
| `src/hooks/useAppointmentAction.ts` (novo) | `useActionPreview`, `useExecuteAction` (React Query). |
| `src/pages/client/appointment-action/ConfirmActionModal.tsx` (novo) | Modal acessível de confirmação. |
| `src/pages/client/appointment-action/AppointmentAction.tsx` (novo) | Página: estados carregando / erro / não permitido / revisão + modal / sucesso. |
| `src/main.tsx` (modificar) | Escolher entre `App` e `AppointmentAction` pelo `pathname`. |

---

### Task 1: Infraestrutura de testes

**Files:**
- Modify: `package.json` (devDependencies + scripts `"test": "vitest run"` e `"test:watch": "vitest"`)
- Create: `vitest.config.ts`, `src/test/setup.ts`
- Test: `src/test/smoke.test.ts`

**Interfaces:**
- Produces: `npm test` roda Vitest em jsdom com `@testing-library/jest-dom` carregado e alias `@` → `./src`.

- [ ] **Step 1:** `npm install` (a worktree não tem `node_modules`) e depois `npm install -D vitest jsdom @testing-library/react @testing-library/user-event @testing-library/jest-dom`. Use a versão do Vitest cuja peer dependency aceita `vite@^8` (confira o aviso do npm; não use `--force`).
- [ ] **Step 2:** Criar `vitest.config.ts` separado do `vite.config.ts` (este carrega plugins do Figma que não interessam aos testes): `defineConfig` de `vitest/config`, plugin `react()`, `resolve.alias['@'] = path.resolve(__dirname, './src')`, `test: { environment: 'jsdom', setupFiles: ['./src/test/setup.ts'], globals: false }`. `src/test/setup.ts` importa `@testing-library/jest-dom/vitest` e registra `afterEach(cleanup)`.
- [ ] **Step 3:** Escrever `src/test/smoke.test.ts`: `it('jsdom e jest-dom disponíveis', () => { const el = document.createElement('div'); document.body.appendChild(el); expect(el).toBeInTheDocument() })`.
- [ ] **Step 4:** Rodar `npm test`. Esperado: 1 teste passando.
- [ ] **Step 5:** Rodar `npx tsc -b` e `npm run lint`; ambos sem novos erros (se `vitest.config.ts` não estiver coberto por `tsconfig.node.json`, adicioná-lo ao `include` dele).
- [ ] **Step 6: Commit** — `chore(testes): configura vitest e testing library`

---

### Task 2: Tipos e funções de formatação/textos

**Files:**
- Create: `src/interfaces/AppointmentAction.ts`, `src/pages/client/appointment-action/format.ts`
- Test: `src/pages/client/appointment-action/format.test.ts`

**Interfaces:**
- Produces (tipos, em `AppointmentAction.ts`):
  ```ts
  export type AppointmentActionType = 'CONFIRM' | 'CANCEL'
  export type BackendAppointmentStatus = 'SCHEDULED' | 'CONFIRMED' | 'CONCLUDED' | 'DENIED' | 'RESCHEDULED'
  export interface AppointmentActionPreview { /* campos exatamente como no contrato */ }
  export interface AppointmentActionResult { action: AppointmentActionType; status: BackendAppointmentStatus; reservationCode: string }
  export type ActionErrorCode = 'MALFORMED' | 'BAD_SIGNATURE' | 'EXPIRED' | 'STALE' | 'ACTION_NOT_ALLOWED' | 'NETWORK' | 'UNKNOWN'
  ```
- Produces (funções, em `format.ts`):
  - `formatDate(isoDate: string): string` — `"2026-11-27"` → `"sexta-feira, 27/11/2026"` (dia da semana calculado com `new Date(y, m - 1, d)`, construtor local).
  - `formatTime(time: string): string` — `"14:30:00"` → `"14:30"`.
  - `formatDateTime(instant: string): string` — `"2026-11-27T02:30:00Z"` → `"26/11/2026 às 23:30"` usando `Intl.DateTimeFormat('pt-BR', { timeZone: 'America/Sao_Paulo', ... })`.
  - `statusLabel(status: BackendAppointmentStatus): string` — `SCHEDULED→'Agendado'`, `CONFIRMED→'Confirmado'`, `CONCLUDED→'Concluído'`, `DENIED→'Cancelado'`, `RESCHEDULED→'Reagendado'`.
  - `actionCopy(action: AppointmentActionType): ActionCopy` com
    ```ts
    interface ActionCopy { pageTitle: string; modalTitle: string; modalDescription: string; confirmLabel: string; successTitle: string; successDescription: string; tone: 'primary' | 'danger' }
    ```
    Valores fixos:
    - `CONFIRM`: pageTitle `'Confirmar presença'`, modalTitle `'Confirmar presença?'`, modalDescription `'Vamos avisar o salão que você comparecerá no horário abaixo.'`, confirmLabel `'Sim, confirmar presença'`, successTitle `'Presença confirmada!'`, successDescription `'Obrigado! Te esperamos no horário marcado.'`, tone `'primary'`.
    - `CANCEL`: pageTitle `'Cancelar agendamento'`, modalTitle `'Cancelar este agendamento?'`, modalDescription `'O horário será liberado para outros clientes. Esta ação não pode ser desfeita por este link.'`, confirmLabel `'Sim, cancelar agendamento'`, successTitle `'Agendamento cancelado'`, successDescription `'Seu horário foi liberado. Quando quiser, faça um novo agendamento.'`, tone `'danger'`.
  - `errorMessage(code: ActionErrorCode, backendDetail?: string): { title: string; description: string }` — títulos: `MALFORMED`/`BAD_SIGNATURE` → `'Link inválido'`; `EXPIRED` → `'Link expirado'`; `STALE` → `'Link desatualizado'`; `ACTION_NOT_ALLOWED` → `'Ação não permitida'`; `NETWORK` → `'Não foi possível conectar'`; `UNKNOWN` → `'Algo deu errado'`. Descrição: `backendDetail` quando informado; senão um texto padrão (para `NETWORK`: `'Verifique sua conexão e tente novamente.'`; para os demais: `'Entre em contato com o salão informando o código da reserva.'`).

- [ ] **Step 1: Escrever os testes que falham** (`format.test.ts`):
  - `formatDate('2026-11-27')` → `'sexta-feira, 27/11/2026'` (rodar o teste com `process.env.TZ` não importa, mas inclua um caso `formatDate('2026-01-01')` → `'quinta-feira, 01/01/2026'` para pegar o deslocamento de fuso).
  - `formatTime('14:30:00')` → `'14:30'`; `formatTime('09:05')` → `'09:05'`.
  - `formatDateTime('2026-11-27T02:30:00Z')` → `'26/11/2026 às 23:30'`.
  - `statusLabel('DENIED')` → `'Cancelado'`.
  - `actionCopy('CANCEL').tone` → `'danger'`; `actionCopy('CONFIRM').confirmLabel` → `'Sim, confirmar presença'`.
  - `errorMessage('EXPIRED', 'Este link expirou.')` → `{ title: 'Link expirado', description: 'Este link expirou.' }`; `errorMessage('NETWORK').description` → `'Verifique sua conexão e tente novamente.'`.
- [ ] **Step 2:** `npm test -- format` → FAIL (módulo inexistente).
- [ ] **Step 3:** Implementar os tipos e as funções com as assinaturas acima.
- [ ] **Step 4:** `npm test -- format` → PASS.
- [ ] **Step 5: Commit** — `feat(agendamento): adiciona tipos e textos da acao por link do e-mail`

---

### Task 3: Serviço HTTP e classificação de erros

**Files:**
- Create: `src/services/appointmentActionApi.ts`
- Test: `src/services/appointmentActionApi.test.ts`

**Interfaces:**
- Consumes: `api` (default export de `src/services/api.ts`), tipos da Task 2.
- Produces:
  - `fetchActionPreview(token: string): Promise<AppointmentActionPreview>` — `api.get('/appointments/actions/preview', { params: { token } })`, retorna `data`.
  - `executeAction(token: string): Promise<AppointmentActionResult>` — `api.post('/appointments/actions', { token })`, retorna `data`.
  - `getActionError(error: unknown): { code: ActionErrorCode; detail?: string }` — se `axios.isAxiosError(error)`: sem `response` → `{ code: 'NETWORK' }`; com `response.data.code` em um dos códigos conhecidos → `{ code, detail: response.data.detail }`; caso contrário `{ code: 'UNKNOWN', detail: response.data?.detail }`. Qualquer outro erro → `{ code: 'UNKNOWN' }`.

- [ ] **Step 1: Testes que falham** — `vi.mock('@/services/api')` com `get`/`post` mockados:
  - `fetchActionPreview('abc')` chama `api.get` com `('/appointments/actions/preview', { params: { token: 'abc' } })` e resolve para o `data` mockado.
  - `executeAction('abc')` chama `api.post` com `('/appointments/actions', { token: 'abc' })`.
  - `getActionError` com um `AxiosError` cujo `response = { status: 410, data: { code: 'EXPIRED', detail: 'Este link expirou.' } }` → `{ code: 'EXPIRED', detail: 'Este link expirou.' }`.
  - `AxiosError` sem `response` → `{ code: 'NETWORK' }`.
  - `AxiosError` com `response.data = { code: 'OUTRO' }` → `code: 'UNKNOWN'`.
  - `new Error('x')` → `{ code: 'UNKNOWN' }`.
  (Crie os erros com `new AxiosError('msg', undefined, undefined, undefined, response as AxiosResponse)`.)
- [ ] **Step 2:** `npm test -- appointmentActionApi` → FAIL.
- [ ] **Step 3:** Implementar.
- [ ] **Step 4:** `npm test -- appointmentActionApi` → PASS.
- [ ] **Step 5: Commit** — `feat(agendamento): adiciona servico de preview e execucao da acao`

---

### Task 4: Modal de confirmação

**Files:**
- Create: `src/pages/client/appointment-action/ConfirmActionModal.tsx`
- Test: `src/pages/client/appointment-action/ConfirmActionModal.test.tsx`

**Interfaces:**
- Produces:
  ```ts
  interface ConfirmActionModalProps {
    open: boolean
    title: string
    description: string
    confirmLabel: string
    cancelLabel?: string          // padrão 'Voltar'
    tone: 'primary' | 'danger'    // variante do Button de confirmação
    loading?: boolean
    onConfirm: () => void
    onClose: () => void
    children?: ReactNode          // resumo do agendamento dentro do modal
  }
  export default function ConfirmActionModal(props: ConfirmActionModalProps): JSX.Element | null
  ```
- Comportamento: `open=false` → não renderiza nada. Overlay `fixed inset-0 z-50 bg-black/40` + painel `Card`; `role="dialog"`, `aria-modal="true"`, `aria-labelledby` apontando para o título. Ao abrir, o foco vai para o botão de confirmação. `Esc` e clique no overlay chamam `onClose`, **exceto** quando `loading` (não fechar no meio do envio). Durante `loading`, os dois botões ficam desabilitados e o de confirmação usa `loading` do `Button`.

- [ ] **Step 1: Testes que falham:**
  - `open=false` → `queryByRole('dialog')` é `null`.
  - `open=true` → `getByRole('dialog', { name: title })` existe; o botão `confirmLabel` tem foco (`toHaveFocus()`).
  - clique em `confirmLabel` → `onConfirm` chamado 1 vez; clique em `'Voltar'` → `onClose` chamado 1 vez.
  - `user.keyboard('{Escape}')` → `onClose` chamado.
  - `loading=true` → botão de confirmação `toBeDisabled()`; `Escape` **não** chama `onClose`.
- [ ] **Step 2:** `npm test -- ConfirmActionModal` → FAIL.
- [ ] **Step 3:** Implementar (listener de `keydown` em `useEffect` dependente de `open`/`loading`; foco com `ref` + `useEffect`).
- [ ] **Step 4:** `npm test -- ConfirmActionModal` → PASS.
- [ ] **Step 5: Commit** — `feat(agendamento): adiciona modal de confirmacao da acao`

---

### Task 5: Hooks + página da ação

**Files:**
- Create: `src/hooks/useAppointmentAction.ts`, `src/pages/client/appointment-action/AppointmentAction.tsx`
- Test: `src/pages/client/appointment-action/AppointmentAction.test.tsx`

**Interfaces:**
- Consumes: Tasks 2, 3, 4; `Button`, `Card`, `Spinner` de `@/components/ui`.
- Produces:
  - `useActionPreview(token: string | null)` — `useQuery({ queryKey: ['appointment-action-preview', token], queryFn: () => fetchActionPreview(token!), enabled: !!token, retry: false, refetchOnWindowFocus: false })`.
  - `useExecuteAction()` — `useMutation({ mutationFn: executeAction })`.
  - `export default function AppointmentAction({ token }: { token: string | null }): JSX.Element` — o token é recebido por prop (lido da URL em `main.tsx`, Task 6), o que torna a página testável.

**Estados da página (em ordem de prioridade):**

| Condição | O que mostrar |
|---|---|
| `token` vazio/nulo | Cartão de erro `errorMessage('MALFORMED')`; nenhuma chamada à API. |
| preview carregando | `Spinner` + `'Carregando seu agendamento…'`. |
| preview com erro | Cartão de erro com `errorMessage(getActionError(err).code, detail)`. |
| execução com sucesso | Cartão de sucesso com `successTitle`/`successDescription`, código da reserva e botão `'Ir para o site'` (`href="/"`). |
| execução com erro | Cartão de erro com `errorMessage(...)` do erro do `POST` (ex.: 409, 410). |
| `preview.allowed === false` | Cartão informativo: título `'Não é possível ' + (CONFIRM ? 'confirmar' : 'cancelar') + ' este agendamento'`, texto `'Este agendamento está com status ' + statusLabel(status) + '.'`, resumo do agendamento; sem modal. |
| `preview.allowed === true` | Título `pageTitle`, resumo do agendamento (serviço, profissional, data `formatDate`, horário `formatTime(start)–formatTime(end)`, código da reserva, `'Link válido até ' + formatDateTime(expiresAt)`), botão para reabrir o modal (rótulo `pageTitle`) e o `ConfirmActionModal` **aberto automaticamente** no primeiro render. Fechar o modal mantém a página; o botão o reabre. |

O resumo do agendamento é um componente local `AppointmentSummary({ preview })` no mesmo arquivo, usado na página e como `children` do modal.

- [ ] **Step 1: Testes que falham** — renderizar `<AppointmentAction token=... />` dentro de `QueryClientProvider` com `new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } })`; `vi.mock('@/services/appointmentActionApi', async (orig) => ({ ...(await orig()), fetchActionPreview: vi.fn(), executeAction: vi.fn() }))` (mantém `getActionError` real). Fixture `preview` com `action: 'CONFIRM'`, `allowed: true`, `status: 'SCHEDULED'`, `date: '2026-11-27'`, `startTime: '14:30:00'`, `endTime: '15:30:00'`, `serviceName: 'Corte feminino'`, `reservationCode: 'AGD-7K2M9P'`.
  - `token={null}` → mostra `'Link inválido'`; `fetchActionPreview` não chamado.
  - preview `CONFIRM` permitido → `findByRole('dialog', { name: 'Confirmar presença?' })` aberto; texto `'Corte feminino'` e `'14:30'` visíveis; `executeAction` **não** chamado.
  - clique em `'Sim, confirmar presença'` → `executeAction` chamado com o token 1 vez; depois `findByText('Presença confirmada!')`.
  - **Review Focus 1:** `executeAction` retornando uma promise pendente; clicar duas vezes no botão de confirmação → `executeAction` chamado 1 vez e botão desabilitado.
  - **Review Focus 2:** `executeAction` rejeita com `AxiosError` 410 `{ code: 'EXPIRED', detail: 'Este link expirou.' }` → `findByText('Link expirado')` e `'Este link expirou.'`; `'Presença confirmada!'` ausente.
  - **Review Focus 3:** rejeição 409 `{ code: 'ACTION_NOT_ALLOWED', detail: 'Este agendamento está com status CONFIRMADO...' }` → `findByText('Ação não permitida')`.
  - preview `CANCEL` com `allowed: false`, `status: 'DENIED'` → `'Não é possível cancelar este agendamento'` e `'Este agendamento está com status Cancelado.'`; `queryByRole('dialog')` nulo.
  - fechar o modal com `'Voltar'` → dialog some; clicar no botão `'Confirmar presença'` da página → dialog volta.
  - `fetchActionPreview` rejeita com 400 `{ code: 'BAD_SIGNATURE', detail: 'Link inválido.' }` → `'Link inválido'`.
- [ ] **Step 2:** `npm test -- AppointmentAction` → FAIL.
- [ ] **Step 3:** Implementar os hooks e a página. Layout: container `max-w-lg mx-auto px-4 py-12`, título com `font-display`; ícones/cores pelo `tone` (`success` para sucesso, `destructive` para erro). Para evitar o duplo `POST`, desabilitar via `mutation.isPending` (já chega ao modal como `loading`).
- [ ] **Step 4:** `npm test` → todos PASS.
- [ ] **Step 5: Commit** — `feat(agendamento): adiciona pagina de confirmacao e cancelamento pelo e-mail`

---

### Task 6: Ligar a rota e verificar ponta a ponta

**Files:**
- Modify: `src/main.tsx`

**Interfaces:**
- Consumes: `AppointmentAction` (Task 5), `ClientLayout` (existente).

- [ ] **Step 1:** Em `main.tsx`, antes do `render`: `const isActionRoute = window.location.pathname.replace(/\/+$/, '').endsWith('/agendamento/acao')` e `const token = new URLSearchParams(window.location.search).get('token')`. Se `isActionRoute`, renderizar `<ClientLayout currentView="home" navigate={() => window.location.assign('/')} onAdminClick={() => window.location.assign('/')}> <AppointmentAction token={token} /> </ClientLayout>`; senão `<App />` como hoje. Manter `QueryClientProvider` envolvendo ambos e corrigir de passagem a vírgula solta `</React.StrictMode>,` que hoje é renderizada como texto.
- [ ] **Step 2:** `npx tsc -b`, `npm run lint` e `npm test` sem erros.
- [ ] **Step 3: Verificação manual** (backend da branch `feat/lembrete-email-confirmacao` rodando em `:8081`, com `APPOINTMENT_TOKEN_SECRET` definido e o seed `backend/scripts/seed-dev.sql` carregado):
  1. Esperar o job de lembrete (ou reduzir `APP_REMINDER_FIXED_DELAY=PT1M`) e abrir o link "Confirmar" do e-mail recebido (ou copiar a URL do campo `html` da tabela `emails`).
  2. Esperado: página com o resumo e modal "Confirmar presença?" aberto; nada muda no banco até o clique.
  3. Clicar em "Sim, confirmar presença" → "Presença confirmada!"; no banco, `appointments.status = 'CONFIRMED'`.
  4. Recarregar a mesma URL → "Não é possível confirmar este agendamento" / status Confirmado.
  5. Abrir o link "Cancelar" do mesmo e-mail → modal de cancelamento; confirmar → "Agendamento cancelado".
  6. Alterar um caractere do token na URL → "Link inválido".
  7. `npm run dev` em `/` continua abrindo a home normalmente.
- [ ] **Step 4: Commit** — `feat(agendamento): habilita a rota /agendamento/acao`

---

## Fora do escopo (decisões registradas)

- Não introduzir React Router agora: o app inteiro navega por estado; a checagem de `pathname` atende a única rota pública nova. Se o projeto adotar roteador depois, basta mover a página para uma rota.
- Sem reagendamento pela página (o backend não oferece essa ação).
- Sem "desfazer" cancelamento (o backend bloqueia `CONFIRM` a partir de `DENIED`).
