<div align="center">

# SIGER

### Sistema Inteligente de Gerenciamento de Reuniões

**Planejamento, execução e acompanhamento de reuniões em um único ambiente.**

[Português](#português) · [English](#english)

</div>

---

## Português

## Sobre o projeto

O **SIGER** é uma aplicação web full-stack desenvolvida para organizar o ciclo de vida de reuniões: planejamento, convite e confirmação de participantes, execução de pautas, registro de atas, distribuição de tarefas e acompanhamento de indicadores.

O repositório é organizado como um monorepositório com duas aplicações independentes:

- **Frontend (`siger/`)**: aplicação Angular responsável pela interface, navegação e interação com os usuários.
- **Backend (`siger-api/`)**: API REST em Spring Boot responsável pelas regras de negócio, autenticação, persistência, notificações, processamento de áudio e geração de relatórios.

## Funcionalidades

### Autenticação e usuários

- Login com autenticação baseada em JWT.
- Access token e refresh token, com renovação e revogação de sessão.
- Fluxo de recuperação e redefinição de senha.
- Perfis de acesso: `ADMIN`, `ORGANIZADOR` e `PARTICIPANTE`.
- Gerenciamento de usuários e atualização dos dados do próprio perfil.

### Gestão de reuniões

- Cadastro, edição, cancelamento e consulta de reuniões.
- Controle de data, horário estimado, duração, local e situação da reunião.
- Ciclo de execução com registro de início e encerramento.
- Salas de reunião presencial e remota.
- Listagem de reuniões relacionadas ao usuário autenticado.

### Participantes e confirmações

- Associação de usuários às reuniões com papéis específicos.
- Registro de participação e confirmação de presença.
- Links de confirmação enviados por e-mail.
- Consulta dos participantes de uma reunião.

### Pautas e atas

- Cadastro e organização de pautas vinculadas à ata da reunião.
- Priorização de pautas (`ALTA`, `MEDIA` e `BAIXA`).
- Definição de responsável, ordem de execução e tempo previsto.
- Cronômetros para acompanhamento do tempo de cada pauta.
- Registro de objetivos, notas e decisões.
- Versionamento de atas, com identificação da versão atual.
- Apoio de IA para estruturar ou resumir informações da reunião.

### Tarefas

- Criação e atribuição de tarefas relacionadas às reuniões.
- Acompanhamento em quadro Kanban, com estados de pendência, andamento e conclusão.
- Definição de responsável e prazo.
- Atualização de status e notificações relacionadas à atribuição.

### Disponibilidade e agendamento

- Cadastro da disponibilidade semanal dos usuários.
- Consulta de intervalos em comum entre participantes.
- Sugestão de melhor horário a partir dos intervalos disponíveis.

### Dashboard, notificações e relatórios

- Dashboard com indicadores de reuniões, comparecimento, duração e tarefas.
- Gráficos de acompanhamento e distribuição de indicadores.
- Notificações internas e preferências de recebimento por e-mail.
- Lembretes automáticos de reunião com antecedência de 24 horas e 1 hora.
- Alerta ao organizador quando não há confirmação de presença próxima à reunião.
- Exportação de atas de reunião em PDF.
- Exportação de relatórios de métricas em PDF, com opção de gráficos.

### Gravação, transcrição e IA

- Captura de áudio pelo microfone do navegador, mediante autorização do usuário.
- Envio do áudio em segmentos para a API.
- Transcrição dos segmentos com a API Google Gemini.
- Consolidação da transcrição e geração de conteúdo de apoio para a ata.
- Armazenamento de arquivos de áudio em diretório configurável (`AUDIO_DIR`).

> **Privacidade:** antes de iniciar uma gravação, informe os participantes e obtenha as autorizações necessárias. Em ambientes hospedados, configure armazenamento persistente para os arquivos de áudio caso eles precisem permanecer disponíveis após reinicializações ou novos deploys.

## Tecnologias utilizadas

| Camada | Tecnologias |
| --- | --- |
| Frontend | Angular 20, TypeScript 5.9, RxJS |
| Interface | Tailwind CSS 4, PrimeNG 20, PrimeFlex, PrimeIcons |
| Estado e reatividade | Angular Signals, NgRx Store e Effects |
| Gráficos | Chart.js |
| Backend | Java 21, Spring Boot 3.3.5, Spring Web |
| Persistência | Spring Data JPA, Hibernate, PostgreSQL |
| Migrações | Flyway |
| Segurança | Spring Security, JWT, BCrypt, access/refresh tokens |
| Documentação da API | Springdoc OpenAPI / Swagger UI |
| E-mail | SendGrid e configuração SMTP do Spring Mail |
| IA e áudio | Google Gemini API, MediaRecorder API |
| Documentos | OpenPDF e JFreeChart |
| Testes | Spring Boot Test, JUnit, H2, Vitest |
| Container | Docker (Dockerfile multi-stage para a API) |

## Arquitetura

```mermaid
flowchart LR
    U[Usuário] --> FE[Frontend Angular]
    FE -->|HTTP / JSON + JWT| API[API Spring Boot]
    API <--> DB[(PostgreSQL<br/>schema bd_siger)]
    API -->|Transcrição e resumo| AI[Google Gemini]
    API -->|E-mails e lembretes| MAIL[SendGrid / SMTP]
    FE -->|Captura de áudio| API
    API --> STORAGE[(Diretório de áudio)]
```

O frontend utiliza componentes standalone, rotas com carregamento sob demanda, guards de autenticação e perfil e interceptors para token, carregamento, erros e modo mock. O estado compartilhado dos indicadores é organizado com NgRx.

No backend, os recursos são organizados em controllers, services, repositories, models, DTOs, filtros e enums. Operações CRUD comuns são reutilizadas por meio de classes base genéricas. O PostgreSQL utiliza o schema `bd_siger`, e a evolução estrutural do banco é controlada pelo Flyway.

## Estrutura do repositório

```text
SIGER/
├── siger/                              # Frontend Angular
│   ├── public/                         # Arquivos públicos e ícones
│   ├── src/
│   │   ├── app/
│   │   │   ├── core/                   # Guards, interceptors, models e services
│   │   │   ├── layout/                 # Layout principal, sidebar e topbar
│   │   │   ├── pages/                  # Funcionalidades e telas
│   │   │   ├── shared/                 # Componentes e pipes compartilhados
│   │   │   └── store/                  # Estado global dos indicadores
│   │   └── environment/                # Configurações por ambiente
│   ├── angular.json
│   └── package.json
│
└── siger-api/                          # Backend Spring Boot
    ├── src/
    │   ├── main/
    │   │   ├── java/br/com/siger/siger_api/
    │   │   │   ├── config/             # Segurança, filtros e áudio
    │   │   │   ├── controller/        # Endpoints REST
    │   │   │   ├── dto/                # Objetos de transferência
    │   │   │   ├── model/              # Entidades JPA
    │   │   │   ├── repository/         # Persistência e consultas
    │   │   │   ├── service/            # Regras de negócio e integrações
    │   │   │   ├── scheduler/          # Processos agendados
    │   │   │   └── ...
    │   │   └── resources/
    │   │       ├── db/migration/       # Migrações Flyway
    │   │       └── application.yml
    │   └── test/                       # Testes automatizados
    ├── Dockerfile
    ├── insomnia_siger.json             # Coleção de requisições da API
    ├── seed_siger_postgresql.sql       # Script SQL para carga de dados
    └── pom.xml
```

## Como executar localmente

### Pré-requisitos

- Java 21.
- Node.js e npm compatíveis com Angular 20.
- PostgreSQL.
- Git.
- Chaves de integração do Google Gemini e SendGrid para utilizar os recursos correspondentes.

### 1. Banco de dados

Crie um banco PostgreSQL para o sistema. Exemplo:

```sql
CREATE DATABASE siger;
```

As migrações Flyway criam e atualizam as tabelas no schema `bd_siger` durante a inicialização da API.

O repositório também contém `siger-api/seed_siger_postgresql.sql` para carga de dados. Utilize esse script apenas em uma base adequada para desenvolvimento ou testes e confira seu conteúdo antes da execução.

### 2. Configurar e iniciar o backend

Entre na pasta da API:

```bash
cd siger-api
```

Crie um arquivo `.env` nessa pasta. O `application.yml` importa esse arquivo quando disponível.

Exemplo de configuração:

```env
# Servidor e banco
PORT=8080
DATABASE_URL=jdbc:postgresql://localhost:5432/siger
DB_USERNAME=postgres
DB_PASSWORD=sua_senha

# Segurança
JWT_SECRET=gere_um_segredo_forte_para_a_aplicacao

# Integração com Gemini
GEMINI_API_KEY=sua_chave_gemini
TRANSCRIPTION_MODEL=gemini-2.5-flash

# E-mail / SMTP
USERNAME_MAIL_TRAP=seu_usuario_smtp
PASSWORD_MAIL_TRAP=sua_senha_smtp
SENDGRID_API_KEY=sua_chave_sendgrid
SENDGRIP_EMAIL_FROM=remetente@dominio.com

# URLs e arquivos
FRONTEND_URL=http://localhost:4200
BACKEND=http://localhost:8080/api
AUDIO_DIR=./data/meeting-audio
```

Substitua todos os valores de exemplo pelas credenciais do seu ambiente. Não compartilhe nem versione o arquivo `.env`.

> **Atenção à porta:** o proxy de desenvolvimento do Angular (`siger/proxy.conf.json`) encaminha as chamadas para `http://localhost:8080`. A API utiliza `10000` como porta padrão no `application.yml`. Para seguir este passo a passo sem alterar o proxy, configure `PORT=8080`. Em outro cenário, ajuste o proxy e a URL de backend para a mesma porta.

Inicie a API:

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows (Prompt de Comando / PowerShell)
.\mvnw.cmd spring-boot:run
```

A API ficará disponível em `http://localhost:8080/api` com a configuração local acima.

Documentação interativa da API:

[http://localhost:8080/api/swagger-ui/index.html](http://localhost:8080/api/swagger-ui/index.html)

### 3. Configurar e iniciar o frontend

Em outro terminal, a partir da raiz do repositório:

```bash
cd siger
npm ci
npm start
```

A aplicação Angular estará disponível em:

[http://localhost:4200](http://localhost:4200)

Com o backend rodando na porta `8080`, o proxy configurado no projeto encaminha as chamadas `/api` para a API local.

### 4. Executar o frontend sem backend (modo mock)

O projeto possui um interceptor com dados simulados em memória. Para iniciar nesse modo:

```bash
cd siger
npx ng serve --configuration mock
```

Contas de demonstração disponíveis no interceptor:

| Perfil | E-mail | Senha |
| --- | --- | --- |
| Administrador | `admin@siger.com` | Qualquer valor não vazio |
| Organizador | `joao@siger.com` | Qualquer valor não vazio |

O modo mock não utiliza o banco PostgreSQL nem a API real. Os dados são simulados pelo frontend e servem para avaliação visual e desenvolvimento de interface.

## Build e testes

### Frontend

```bash
cd siger
npm run build
npm test
```

### Backend

```bash
cd siger-api

# Testes automatizados
./mvnw test

# Empacotar a aplicação
./mvnw clean package
```

No Windows, utilize `mvnw.cmd` no lugar de `./mvnw`.

## Docker

A pasta `siger-api/` contém um Dockerfile multi-stage que compila a API com Maven e Java 21 e gera uma imagem de execução com Java 21 JRE.

```bash
cd siger-api
docker build -t siger-api .
```

Ao executar o container, injete as variáveis de ambiente necessárias e configure o armazenamento de áudio. O Dockerfile expõe a porta `10000` por padrão; ajuste `PORT` e o mapeamento de portas conforme o ambiente de execução.

## Configuração e cuidados antes de produção

- Mantenha `JWT_SECRET`, credenciais do banco, Gemini e SendGrid somente em variáveis de ambiente/secret manager.
- Revise as regras de autorização no `SecurityConfig`. Guards do Angular melhoram a navegação, mas não substituem a autorização no backend.
- Configure CORS, cookies/tokens, limites de upload e políticas de acesso de acordo com o domínio de produção.
- Configure armazenamento persistente para `AUDIO_DIR` em ambientes containerizados; o filesystem efêmero pode perder gravações após reinicializações ou deploys.
- Verifique o provedor de e-mail e as credenciais antes de habilitar convites, redefinição de senha e lembretes.
- A gravação depende de permissão do microfone do navegador e de contexto seguro (HTTPS em ambientes hospedados; localhost é permitido para desenvolvimento).
- O arquivo `siger/BACKEND_GUIDE.md` contém observações de integração que podem não refletir a implementação atual; confira o código e os controllers antes de usá-lo como contrato definitivo. A API atual já possui implementação de tarefas.

---

## English

## About

**SIGER (Intelligent Meeting Management System)** is a full-stack web application for managing the meeting lifecycle, from scheduling and participant invitations to agendas, meeting minutes, tasks, notifications, and performance reports.

The repository is a monorepo containing two applications:

- **Frontend (`siger/`)** — Angular application for the user interface and client-side workflows.
- **Backend (`siger-api/`)** — Spring Boot REST API for business rules, authentication, persistence, notifications, audio processing, and PDF generation.

## Main features

- **Authentication and roles:** JWT access/refresh tokens, password recovery, and `ADMIN`, `ORGANIZADOR`, and `PARTICIPANTE` profiles.
- **Meetings:** create, edit, cancel, start, and finalize meetings; manage dates, duration, location, and participants.
- **Attendance:** participant roles, attendance responses, and email-based confirmation links.
- **Agendas and minutes:** prioritized agenda topics, assigned participants, timers, objectives, notes, decisions, and versioned minutes.
- **Tasks:** meeting-related tasks with assignees, due dates, and Kanban status tracking.
- **Availability:** weekly availability management, common time-slot calculation, and suggested meeting times.
- **Dashboard and reports:** meeting and attendance indicators, charts, PDF meeting minutes, and PDF metrics reports.
- **Notifications:** in-app notifications, email preferences, scheduled reminders 24 hours and 1 hour before meetings, and organizer alerts when attendance has not been confirmed.
- **Audio and AI:** browser microphone recording, segmented uploads, Google Gemini transcription, and AI-assisted meeting summaries.

## Tech stack

| Layer | Technologies |
| --- | --- |
| Frontend | Angular 20, TypeScript 5.9, RxJS, Angular Signals |
| UI | Tailwind CSS 4, PrimeNG 20, PrimeFlex, PrimeIcons |
| State | NgRx Store and Effects |
| Charts | Chart.js |
| Backend | Java 21, Spring Boot 3.3.5, Spring Web |
| Data | Spring Data JPA, Hibernate, PostgreSQL, Flyway |
| Security | Spring Security, JWT, BCrypt |
| API docs | Springdoc OpenAPI / Swagger UI |
| Integrations | Google Gemini API, SendGrid, SMTP |
| PDF | OpenPDF, JFreeChart |
| Tests | JUnit, Spring Boot Test, H2, Vitest |

## Run locally

### Requirements

- Java 21
- Node.js and npm compatible with Angular 20
- PostgreSQL
- Gemini and SendGrid credentials for the corresponding integrations

### 1. Create the database

```sql
CREATE DATABASE siger;
```

Flyway applies the database migrations and manages the `bd_siger` schema when the API starts.

### 2. Configure and run the backend

```bash
cd siger-api
```

Create a `.env` file in this folder:

```env
PORT=8080
DATABASE_URL=jdbc:postgresql://localhost:5432/siger
DB_USERNAME=postgres
DB_PASSWORD=your_password
JWT_SECRET=replace_with_a_strong_secret
GEMINI_API_KEY=your_gemini_key
TRANSCRIPTION_MODEL=gemini-2.5-flash
USERNAME_MAIL_TRAP=your_smtp_username
PASSWORD_MAIL_TRAP=your_smtp_password
SENDGRID_API_KEY=your_sendgrid_key
SENDGRIP_EMAIL_FROM=sender@example.com
FRONTEND_URL=http://localhost:4200
BACKEND=http://localhost:8080/api
AUDIO_DIR=./data/meeting-audio
```

Keep credentials out of version control. The `SENDGRIP_EMAIL_FROM` variable is spelled this way in the current `application.yml`; keep the name aligned with the configuration unless you update both.

Run the API:

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

Local API base URL: `http://localhost:8080/api`.

Swagger UI: [http://localhost:8080/api/swagger-ui/index.html](http://localhost:8080/api/swagger-ui/index.html).

The Angular development proxy targets port `8080`, while the API defaults to port `10000`; set `PORT=8080` for this local setup or update the proxy configuration.

### 3. Configure and run the frontend

```bash
cd siger
npm ci
npm start
```

Open [http://localhost:4200](http://localhost:4200).

### 4. Run with mock data

```bash
cd siger
npx ng serve --configuration mock
```

Mock credentials:

- Admin: `admin@siger.com` — any non-empty password.
- Organizer: `joao@siger.com` — any non-empty password.

Mock mode uses in-memory frontend data and does not require the backend or PostgreSQL database.

## Build and test

```bash
# Frontend
cd siger
npm run build
npm test

# Backend
cd siger-api
./mvnw test
./mvnw clean package
```

On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Docker

The backend includes a multi-stage Dockerfile based on Maven and Java 21:

```bash
cd siger-api
docker build -t siger-api .
```

Provide the required environment variables at runtime. The image exposes port `10000` by default. Configure persistent storage for the audio directory when deploying containers.

## Production notes

Review backend authorization rules, CORS, token handling, upload limits, email credentials, and persistent audio storage before deployment. Frontend route guards are not a replacement for backend authorization. Recording requires microphone permission and HTTPS in hosted environments.

---

<div align="center">

Developed by [Thiago Neves](https://github.com/ThiagoSevenn)

</div>
