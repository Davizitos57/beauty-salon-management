<p align="center">
  <img src="frontend/salao-api/public/logo-elisete.png" alt="Elisete Cabeleireira" width="220" />
</p>

# Beauty Salon Management — Elisete Cabeleireira

Sistema web de gerenciamento de salão de beleza desenvolvido como projeto acadêmico da disciplina de Sistemas Web I, do curso de Sistemas de Informação da Universidade Federal de Ouro Preto (UFOP).

## Sobre o projeto

A aplicação tem como objetivo digitalizar e centralizar a gestão dos atendimentos do salão, facilitando o agendamento de serviços pelos clientes e a organização da rotina das profissionais. O sistema integra uma interface pública de atendimento com uma área restrita de gerenciamento, permitindo acompanhar reservas, horários, serviços e avaliações em um único ambiente.

- [Clique aqui](https://drive.google.com/drive/u/1/folders/1c6WDNIYNIu4_IywBlfFaRXDvGXEqpyTB) para acessar a documentação completa da aplicação
- [Clique aqui](https://youtu.be/Srw-AOTtf0Y) para acessar o vídeo demonstrativo da aplicação 

## Funcionalidades principais

### Área do cliente

- Consulta ao catálogo de serviços, preços, duração e disponibilidade.
- Agendamento de até cinco serviços em uma mesma reserva, com seleção de profissional.
- Recebimento de notificações por e-mail relacionadas aos agendamentos.
- Confirmação e cancelamento de reservas por meio de links enviados por e-mail.
- Envio de dúvidas ao salão e consulta às avaliações públicas.
- Avaliação do atendimento concluído por meio de link individual, com nota de 1 a 5 e comentário opcional.

### Área administrativa

- Dashboard de acompanhamento dos atendimentos.
- Gerenciamento de profissionais, serviços e horários de funcionamento.
- Acompanhamento, confirmação, conclusão, cancelamento e reagendamento de reservas.
- Gerenciamento de dúvidas e visualização das avaliações dos clientes.
- Cadastro e redefinição de senhas das profissionais.

### Área da profissional

- Consulta à própria agenda e gerenciamento dos seus atendimentos.
- Configuração do expediente e atualização dos dados pessoais.
- Visualização das avaliações relacionadas aos seus atendimentos.
- Autenticação com troca obrigatória da senha temporária no primeiro acesso.

## Tecnologias utilizadas

| Tecnologia | Finalidade |
| --- | --- |
| <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/java/java-original.svg" width="24" alt="" /> Java 21 | Linguagem do backend |
| <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/spring/spring-original.svg" width="24" alt="" /> Spring Boot | API REST e regras de negócio |
| Spring Security | Autenticação, autorização e proteção de senhas com BCrypt |
| Spring Data JPA / Hibernate | Persistência e acesso aos dados |
| <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/gradle/gradle-original.svg" width="24" alt="" /> Gradle | Build e gerenciamento de dependências |
| <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/react/react-original.svg" width="24" alt="" /> React | Interface web |
| <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/typescript/typescript-original.svg" width="24" alt="" /> TypeScript | Desenvolvimento do frontend |
| <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/vitejs/vitejs-original.svg" width="24" alt="" /> Vite | Ambiente de desenvolvimento e build |
| <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/tailwindcss/tailwindcss-original.svg" width="24" alt="" /> Tailwind CSS | Estilização da interface |
| Axios / TanStack Query | Comunicação com a API e gerenciamento de dados remotos |
| <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/postgresql/postgresql-original.svg" width="24" alt="" /> PostgreSQL 17 | Banco de dados relacional |
| <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/docker/docker-original.svg" width="24" alt="" /> Docker / Docker Compose | Containerização e orquestração local |
| Spring Mail / Thymeleaf | Envio de e-mails SMTP e templates HTML |
| JUnit / Vitest | Testes automatizados |

## Arquitetura e estrutura do projeto

O sistema é dividido em frontend, backend e banco de dados. O frontend consome a API REST do backend, que centraliza as regras de negócio, a persistência e o envio de notificações.

```text
beauty-salon-management/
├── backend/
│   ├── database/seeds/     # Scripts de carga inicial
│   ├── src/main/          # Código e recursos do backend
│   ├── src/test/          # Testes do backend
│   ├── build.gradle
│   └── Dockerfile
├── frontend/
│   └── salao-api/
│       ├── public/        # Recursos públicos e identidade visual
│       ├── src/           # Código do frontend
│       ├── package.json
│       └── Dockerfile
├── .env.example
├── docker-compose.yml
└── README.md
```

## Como executar o projeto

### 1. Pré-requisitos

- Git
- Docker Engine ou Docker Desktop
- Docker Compose V2

Não é necessário instalar Java, Node.js ou PostgreSQL diretamente na máquina para executar o sistema com Docker Compose.

### 2. Obter o projeto

Clone este repositório pelo endereço disponibilizado na opção **Code** do GitHub e acesse a pasta `beauty-salon-management` pelo terminal.

### 3. Configurar as variáveis de ambiente

Na raiz do projeto, copie o arquivo `.env.example` para `.env`.

**Linux/macOS:**

```bash
cp .env.example .env
```

**Windows (PowerShell):**

```powershell
Copy-Item .env.example .env
```

Edite o arquivo `.env` de acordo com o ambiente local. Exemplo:

```dotenv
# Banco de dados
POSTGRES_DB=beauty_salon_db
POSTGRES_USER=postgres
POSTGRES_PASSWORD=senha_do_banco
POSTGRES_PORT=5434

# Backend
BACKEND_PORT=8081
SPRING_JPA_HIBERNATE_DDL_AUTO=update
APPOINTMENT_TOKEN_SECRET=substitua_por_um_segredo_longo_e_aleatorio

# Envio de e-mails
SPRING_MAIL_USERNAME=seu_email@gmail.com
SPRING_MAIL_PASSWORD=senha_de_aplicativo

# Credenciais administrativas
ADMIN_USERNAME=admin
ADMIN_PASSWORD=sua_senha_administrativa
APP_DEFAULT_PROFESSIONAL_PASSWORD=12345678

# Configurações da aplicação
APP_SEED_ENABLED=true
APP_REVIEWS_INCLUDE_DEMO=true
APP_TIMEZONE=America/Sao_Paulo

# Frontend
FRONTEND_PORT=5174
VITE_API_URL=http://localhost:8081
APP_FRONTEND_URL=http://localhost:5174
```

Substitua os valores ilustrativos pelas suas próprias credenciais. Não versione o arquivo `.env`.

| Variável | Descrição |
| --- | --- |
| `POSTGRES_*` | Credenciais, nome e porta do banco de dados. |
| `BACKEND_PORT` / `FRONTEND_PORT` | Portas locais dos serviços. |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Estratégia de atualização do esquema do banco. |
| `APPOINTMENT_TOKEN_SECRET` | Segredo utilizado na assinatura dos tokens de agendamento e avaliação. |
| `SPRING_MAIL_USERNAME` / `SPRING_MAIL_PASSWORD` | Credenciais SMTP para envio de notificações. |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | Credenciais de acesso administrativo. |
| `APP_DEFAULT_PROFESSIONAL_PASSWORD` | Senha temporária das profissionais cadastradas pelo painel. |
| `APP_SEED_ENABLED` | Habilita a carga inicial de dados. |
| `APP_REVIEWS_INCLUDE_DEMO` | Controla a exibição das avaliações demonstrativas na área pública. |
| `APP_TIMEZONE` | Fuso horário utilizado pela aplicação. |
| `VITE_API_URL` | Endereço da API consumida pelo frontend. |
| `APP_FRONTEND_URL` | Endereço utilizado na geração dos links enviados por e-mail. |

Para testar o envio de e-mails com Gmail, configure uma conta com verificação em duas etapas e uma senha de aplicativo, quando disponível. Utilize essa senha em `SPRING_MAIL_PASSWORD`, e não a senha principal da conta.

### 4. Construir e iniciar os containers

Na raiz do projeto, execute:

```bash
docker compose config --quiet
docker compose up -d --build
```

Verifique os serviços:

```bash
docker compose ps
```

### 5. Acessar o sistema

| Serviço | Endereço padrão |
| --- | --- |
| Frontend | http://localhost:5174 |
| Backend (API) | http://localhost:8081 |
| PostgreSQL | localhost:5434 |

Os endereços acima consideram as portas do exemplo. O acesso administrativo é realizado pela área restrita com as credenciais definidas no `.env`.

As profissionais demonstrativas do seed utilizam a senha inicial `12345678`, com troca obrigatória no primeiro acesso. Para novas profissionais, a senha temporária segue a configuração da aplicação. Essas credenciais demonstrativas são destinadas exclusivamente ao ambiente acadêmico local.

### 6. Comandos úteis

```bash
# Acompanhar os logs do backend
docker compose logs -f backend

# Reconstruir somente o backend após alterações no código
docker compose up -d --build backend

# Recriar o backend após alterações nas variáveis de ambiente
docker compose up -d --force-recreate backend

# Encerrar os serviços preservando os dados
docker compose down
```

Os dados do PostgreSQL são persistidos em um volume Docker. Evite utilizar `docker compose down -v`, pois esse comando remove os volumes e pode excluir os dados cadastrados.

## Créditos

Projeto acadêmico desenvolvido para a disciplina de **Sistemas Web I** do curso de **Sistemas de Informação**.

- **Instituição:** Universidade Federal de Ouro Preto (UFOP).
- **Unidade acadêmica:** Instituto de Ciências Exatas e Aplicadas (ICEA) — João Monlevade, MG.
- **Professor:** Fernando Bernandes de Oliveira
- **Alunos responsáveis:** Davi Abner Almeida Santiago (23.2.8006) e Maria Clara Barbosa Fernandes (23.2.8021)
- **Contexto de aplicação:** Elisete Cabeleireira