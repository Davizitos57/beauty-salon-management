# Atributos das Entidades — Salão da Elisete

Documento atualizado conforme a modelagem de dados implementada no backend do sistema Beauty Salon Management.

Os atributos são apresentados em português para facilitar a leitura do modelo conceitual. Entre crases estão os nomes das colunas correspondentes no PostgreSQL.

- **PK:** chave primária.
- **FK:** chave estrangeira.
- **Único:** restrição de unicidade definida no banco de dados.

Os identificadores das entidades são do tipo UUID, exceto a chave primária de Horário de Funcionamento, que corresponde ao dia da semana.

## 1. Cliente

**Entidade Java:** `Client` | **Tabela:** `clients`

- id_cliente (PK) — `id`
- nome — `name`
- telefone (único) — `cellphone_number`
- email (opcional) — `email`

## 2. Profissional

**Entidade Java:** `Professional` | **Tabela:** `professionales`

- id_profissional (PK) — `id`
- nome — `name`
- telefone (único) — `cellphone_number`
- email — `email`
- senha_hash — `password`
- ativo — `active`
- administrador — `admin`
- deve_alterar_senha — `must_change_password`
- criado_em — `created_at`

A administradora também é representada pela entidade Profissional, sendo diferenciada pelo atributo `admin`. As senhas válidas são armazenadas como hashes BCrypt, e a troca da senha temporária é controlada pelo atributo `must_change_password`.

## 3. Serviço

**Entidade Java:** `SalonService` | **Tabela:** `services`

- id_servico (PK) — `id`
- nome — `name`
- descricao — `description`
- preco — `price`
- duracao_media_min — `duration`
- observacoes — `observations`
- categoria — `category`
- popular — `is_popular`
- ativo — `active`

Categorias: cabelo (`HAIR`), unhas (`NAILS`), estética (`AESTHETIC`) e sobrancelhas (`EYEBROW`).

## 4. Agendamento

**Entidade Java:** `Appointment` | **Tabela:** `appointments`

- id_agendamento (PK) — `id`
- id_cliente (FK) — `client_id`
- codigo_reserva — `reservation_code`
- status — `status`
- observacao_geral — `general_observation`
- criado_em — `created_at`
- atualizado_em — `last_update_at`
- lembrete_enviado_em — `reminder_sent_at`
- solicitacao_avaliacao_enviada_em — `review_request_sent_at`

O agendamento reúne os serviços reservados por um cliente. Cada reserva pode conter de um a cinco itens. As datas de envio dos e-mails permanecem nulas enquanto o respectivo envio não tiver sido registrado.

Status: `SCHEDULED`, `PENDING_CONFIRMATION`, `CONFIRMED`, `CONCLUDED`, `DENIED` e `RESCHEDULED`.

## 5. Item_Agendamento

**Entidade Java:** `AppointmentItem` | **Tabela:** `appointment_items`

- id_item_agendamento (PK) — `id`
- id_agendamento (FK) — `appointment_id`
- id_servico (FK) — `service_id`
- id_profissional (FK) — `professional_id`
- data_hora_inicio — `start_date_time`
- data_hora_fim — `end_date_time`
- duracao_prevista_min — `planned_duration`
- preco_aplicado — `applied_price`
- status — `status`
- observacao — `observation`

Cada item representa um serviço de uma reserva, com uma profissional responsável, horário, duração e preço próprios. O preço aplicado é armazenado separadamente do preço atual do catálogo.

Status: `SCHEDULED`, `CONFIRMED`, `CONCLUDED` e `CANCELED`.

## 6. Horário_Atendimento

**Entidade Java:** `Schedule` | **Tabela:** `schedules`

- id_horario (PK) — `id`
- id_profissional (FK) — `professional_id`
- dia_semana — `day_of_week`
- hora_inicio — `start_time`
- hora_fim — `end_time`
- bloqueado — `blocked`
- ativo — `active`

Representa os intervalos semanais de atendimento e de bloqueio de cada profissional. Na implementação atual, os horários bloqueados são representados pelo atributo `blocked`, e não por uma entidade separada.

## 7. Horário_Funcionamento

**Entidade Java:** `BusinessHours` | **Tabela:** `business_hours`

- dia_semana (PK) — `day_of_week`
- aberto — `is_open`
- hora_inicio — `start_time`
- hora_fim — `end_time`

Define o horário geral de funcionamento do salão para cada dia da semana. Os expedientes das profissionais devem respeitar esse horário.

## 8. Histórico

**Entidade Java:** `AppointmentHistory` | **Tabela:** `appointment_history`

- id_historico (PK) — `id`
- id_agendamento (FK) — `appointment_id`
- tipo_evento — `type`
- data_hora_evento — `changed_at`
- descricao — `descricao`
- status_anterior — `previous_status`
- status_novo — `new_status`
- data_anterior — `previous_date`
- hora_anterior — `previous_time`
- data_nova — `new_date`
- hora_nova — `new_time`

Registra a criação e as alterações dos agendamentos, incluindo mudanças de status e reagendamentos.

Tipos de evento: `CREATED`, `STATUS_CHANGED`, `RESCHEDULED` e `NOTES_UPDATED`.

## 9. Dúvida

**Entidade Java:** `Question` | **Tabela:** `questions`

- id_duvida (PK) — `id`
- id_cliente (FK) — `client_id`
- nome_contato — `contact_name`
- telefone_contato — `contact_phone`
- email_contato — `contact_email`
- pergunta — `pergunta`
- resposta — `resposta`
- status — `status`
- data_envio — `data_envio`
- data_resposta — `data_resposta`

Armazena as dúvidas dos clientes e as respectivas respostas. Os dados de contato permitem preservar as informações fornecidas no momento do envio da dúvida. O atributo `assunto` do planejamento inicial não existe na entidade implementada.

Status: `PENDING` e `ANSWERED`.

## 10. Avaliação

**Entidade Java:** `Review` | **Tabela:** `reviews`

- id_avaliacao (PK) — `id`
- id_agendamento (FK, único) — `appointment_id`
- nota — `nota`
- comentario (opcional) — `comentario`
- data_avaliacao — `data_postagem`

Cada agendamento concluído pode possuir, no máximo, uma avaliação. A nota deve estar entre 1 e 5, e o comentário possui limite de 1.000 caracteres.

## 11. Profissional_Serviço

**Entidade Java:** `ProfessionalService` | **Tabela:** `professional_service`

- id_profissional_servico (PK) — `id`
- id_profissional (FK) — `professional_id`
- id_servico (FK) — `service_id`

Entidade associativa que representa os serviços que cada profissional está habilitada a realizar, implementando o relacionamento muitos-para-muitos entre Profissional e Serviço.

## 12. E-mail

**Entidade Java:** `Email` | **Tabela:** `emails`

- id_email (PK) — `id`
- id_usuario — `user_id`
- remetente — `email_from`
- destinatario — `email_to`
- assunto — `subject`
- conteudo_texto — `text`
- conteudo_html — `html`
- data_hora_envio — `send_email_date`
- status — `status_email`

Registra os dados e o resultado do envio de e-mails do sistema. O campo `user_id` é um UUID simples, sem relacionamento JPA ou chave estrangeira declarada na entidade.

Status: `SENT` e `ERROR`.

---

## Relacionamentos principais

| Entidades | Cardinalidade na regra de negócio |
| --- | --- |
| Cliente — Agendamento | Um cliente pode possuir vários agendamentos; cada agendamento pertence a um cliente. |
| Cliente — Dúvida | Um cliente pode enviar várias dúvidas; cada dúvida pertence a um cliente. |
| Agendamento — Item_Agendamento | Um agendamento possui de um a cinco itens; cada item pertence a um agendamento. |
| Serviço — Item_Agendamento | Um serviço pode constar em vários itens; cada item referencia um serviço. |
| Profissional — Item_Agendamento | Uma profissional pode atender vários itens; cada item referencia uma profissional. |
| Profissional — Horário_Atendimento | Uma profissional pode possuir vários intervalos de expediente ou bloqueio; cada intervalo pertence a uma profissional. |
| Profissional — Serviço | Muitos-para-muitos, por meio de Profissional_Serviço. |
| Agendamento — Histórico | Um agendamento pode possuir vários registros de histórico; cada registro pertence a um agendamento. |
| Agendamento — Avaliação | Um agendamento pode possuir zero ou uma avaliação; cada avaliação pertence a um agendamento. |

Horário_Funcionamento e E-mail não possuem associações JPA diretas com as demais entidades. O horário de funcionamento é utilizado pelas regras de disponibilidade.

## Observações sobre o modelo conceitual

O modelo conceitual apresenta 11 entidades e 9
relacionamentos, enquanto a implementação possui 12
tabelas de domínio, devido à materialização do
relacionamento muitos-para-muitos entre Profissional
e Serviço pela tabela associativa `professional_service`.

Os atributos foram omitidos do diagrama conceitual
para preservar sua organização visual e facilitar
a leitura, sendo detalhados neste documento.
