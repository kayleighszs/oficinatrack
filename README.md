# OficinaTrack

API REST para acompanhar os atendimentos de uma oficina mecânica, do cadastro do cliente até a entrega do veículo.

## Objetivos

Uma oficina costuma controlar ordens de serviço, peças e orçamentos em papel ou planilhas, e o cliente fica sem saber em que pé está o seu carro. O OficinaTrack centraliza esse fluxo e tem quatro objetivos:

- **Organizar o atendimento:** cadastrar clientes e veículos e abrir uma Ordem de Serviço (OS) que passa por status bem definidos (recebida, em diagnóstico, aguardando aprovação, em execução, finalizada, entregue ou orçamento recusado), com histórico de cada mudança.
- **Controlar orçamento e estoque:** montar o orçamento com serviços do catálogo e peças do estoque, com total calculado pelo backend, e dar baixa no estoque de forma atômica quando o cliente aprova.
- **Dar transparência ao cliente:** gerar um acesso público e exclusivo para o cliente consultar a sua OS e aprovar ou recusar o orçamento, sem precisar de login.
- **Apoiar a gestão:** consultas filtráveis de OS e relatórios, como o tempo médio de execução.

### Perfis de acesso

| Perfil | O que faz |
|---|---|
| `GESTOR` | Acesso total, inclusive cadastro e movimentação de estoque e relatórios |
| `ATENDENTE` | Cadastra clientes e veículos, abre OS, cria e envia orçamentos, emite o acesso público e confirma a entrega |
| `MECANICO` | Consulta dados, registra o diagnóstico, inclui serviços e peças e finaliza a OS |
| Cliente (público) | Consulta a própria OS e decide o orçamento com um token exclusivo, em `/publico` |

## Tecnologias

Java 21, Spring Boot 4, Spring Security com JWT, Spring Data JPA, PostgreSQL 16, Flyway, MapStruct, springdoc (OpenAPI/Swagger), Testcontainers, JaCoCo e Docker.

## Arquitetura utilizada

Backend Spring Boot em **arquitetura hexagonal (portas e adaptadores) por módulo de negócio**. O domínio é Java puro. Os casos de uso falam com o mundo externo só por portas. Banco, HTTP, JWT, e-mail e outros módulos ficam em adaptadores. A decisão está em [`docs/adr/0001-arquitetura-hexagonal.md`](docs/adr/0001-arquitetura-hexagonal.md).

```mermaid
flowchart LR
    subgraph entrada["Adaptadores de entrada"]
        web["Controllers REST<br/>filtros JWT e webhook"]
    end
    subgraph aplicacao["Aplicação"]
        in["port/in<br/>casos de uso"]
        service["service"]
        out["port/out"]
    end
    dominio["Domínio<br/>Java puro"]
    subgraph saida["Adaptadores de saída"]
        jpa["JPA / PostgreSQL"]
        acl["ACL para outros módulos"]
        infra["E-mail, JWT"]
    end
    web --> in
    service -. implementa .-> in
    service --> dominio
    service --> out
    jpa -. implementa .-> out
    acl -. implementa .-> out
    infra -. implementa .-> out
```

Os módulos só conversam pelas portas de entrada uns dos outros:

```mermaid
flowchart LR
    ordemservico --> cliente
    ordemservico --> veiculo
    ordemservico --> catalogoservicos
    ordemservico --> estoque
    veiculo --> cliente
    publico --> ordemservico
```

A aplicação utiliza:
- API REST com Spring Boot e contrato OpenAPI;
- Spring Security com autenticação JWT e chave de API para o webhook;
- Persistência com Spring Data JPA e Flyway, isolada nos adaptadores;
- Regras de arquitetura verificadas no build com ArchUnit.

## Banco de dados

O projeto utiliza PostgreSQL 16 como banco de dados
relacional.

A escolha foi motivada por:
- Suporte a transações ACID;
- Integridade referencial;
- Confiabilidade na persistência dos dados;
- Suporte a relacionamentos entre entidades;
- Compatibilidade com Spring Data JPA.

O banco é inicializado automaticamente por meio
do Docker Compose, e suas alterações estruturais
são controladas pelo Flyway.

## Como rodar (recomendado: Docker)

É o caminho mais simples. **Você só precisa do Docker.** Não precisa instalar Java, Maven nem PostgreSQL.

**Pré-requisito:** [Docker Desktop](https://www.docker.com/products/docker-desktop/) (Windows/Mac) ou Docker Engine com Compose v2 (Linux), **aberto e em execução**.

```bash
# 1. Baixe o projeto
git clone https://github.com/kayleighszs/oficinatrack.git
cd oficinatrack

# 2. Crie o arquivo de configuração (os valores do exemplo já funcionam)
cp .env.example .env          # no PowerShell: Copy-Item .env.example .env

# 3. Suba o banco e a aplicação
docker compose up --build
```

Na primeira vez a imagem leva alguns minutos para ser construída. Quando aparecer `Started OficinatrackApplication`, está pronto:

| O quê | Endereço |
|---|---|
| Swagger (documentação interativa) | http://localhost:8080/swagger-ui.html |
| API | http://localhost:8080 |
| PostgreSQL (DBeaver, psql) | `localhost:5433`, banco `oficina`, usuário e senha `postgres` |

O banco é criado e as migrations do Flyway rodam sozinhas. Para parar tudo, use `Ctrl+C` ou, em outro terminal, `docker compose down`.

### Primeiro acesso

Na primeira execução são criados três usuários, a partir do `.env`:

| Usuário | Senha | Perfil |
|---|---|---|
| `gestor` | `troque-esta-senha` | GESTOR |
| `atendente` | `troque-esta-senha` | ATENDENTE |
| `mecanico` | `troque-esta-senha` | MECANICO |

Faça login para obter o token:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"usuario":"gestor","senha":"troque-esta-senha"}'
```

A resposta traz `{"token":"..."}`. Use-o nas demais chamadas com o cabeçalho `Authorization: Bearer <token>`.
No Swagger, clique em **Authorize** e cole apenas o token.

> O token expira em 30 minutos (`JWT_EXPIRATION`). Em qualquer ambiente fora do seu computador, troque as senhas e o `JWT_SECRET` no `.env`.

### Comandos úteis

```bash
docker compose up -d --build   # sobe em segundo plano
docker compose logs -f app     # acompanha os logs da aplicação
docker compose ps              # estado e healthcheck dos serviços
docker compose down            # para os containers (mantém os dados)
docker compose down -v         # para e APAGA os dados do banco
```

### Configuração (`.env`)

Todas as variáveis têm exemplo em [.env.example](.env.example).

| Variável | Padrão | Descrição |
|---|---|---|
| `JWT_SECRET` | (obrigatória) | Chave de assinatura dos tokens, com no mínimo 32 caracteres |
| `JWT_EXPIRATION` | `1800000` | Validade do token, em milissegundos |
| `GESTOR_*`, `ATENDENTE_*`, `MECANICO_*` | vazio | Usuário e senha criados na primeira execução. Se vazios, o usuário não é criado |
| `PUBLIC_ACCESS_EXPIRATION_DAYS` | `7` | Validade do acesso público do cliente, em dias |
| `OPENAPI_ENABLED` | `true` | Liga ou desliga o Swagger |
| `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | `oficina`, `postgres`, `postgres` | Banco de dados |
| `DB_PORT` | `5433` | Porta do banco no seu computador |
| `APP_PORT` | `8080` | Porta da aplicação no seu computador |
| `WEBHOOK_API_KEY` | vazio | Chave exigida no header `X-Webhook-Key` do webhook de decisão do orçamento. Vazia, o webhook recusa toda chamada |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | vazio no Docker Compose, `587` | Servidor SMTP dos avisos ao cliente. Com `MAIL_HOST` vazio, o e-mail só aparece no log |
| `MAIL_FROM` | `nao-responda@oficinatrack.local` | Remetente dos avisos |

## Rodando sem Docker para a aplicação (desenvolvimento)

Requer Java 21. O banco continua no Docker e a aplicação roda pela linha de comando ou pela IDE:

```bash
docker compose up -d db
set -a; source .env; set +a      # carrega as variáveis (Git Bash / Linux / Mac)
./mvnw spring-boot:run
```

No PowerShell, defina as variáveis manualmente (por exemplo `$env:JWT_SECRET="..."`) ou configure-as na sua IDE.

## Testes

```bash
./mvnw verify
```

Os testes de integração usam o Testcontainers, então precisam do **Docker em execução**. O build também falha se:
- a cobertura das regras de domínio e aplicação ficar abaixo de 80%;
- alguma regra da arquitetura hexagonal for quebrada (`ArquiteturaTest`, com ArchUnit);
- o contrato `/v3/api-docs` mudar em relação a `src/test/resources/contrato/openapi.json`. Uma mudança intencional se grava com `./mvnw verify -Dcontrato.atualizar=true` e é revisada no diff do PR.

## Fluxo principal da API

1. Cadastre o cliente (`POST /clientes`) e o veículo (`POST /veiculos`).
2. Abra a OS (`POST /ordens-servico`) e registre o diagnóstico.
3. Inclua serviços (`/itens-servico`) e peças (`/itens-peca`).
4. Crie e envie o orçamento (`/orcamentos`).
5. Emita o acesso público para o cliente (`POST /ordens-servico/{id}/acessos-publicos`).
6. O cliente consulta e decide o orçamento em `/publico/ordens-servico/{numeroOs}`, com o token recebido.
7. Finalize o serviço (`/finalizacoes`) e confirme a entrega (`/entregas`).

| Recurso | Rotas |
|---|---|
| Autenticação | `POST /auth/login` |
| Clientes e veículos | `/clientes`, `/veiculos` |
| Catálogo de serviços | `/servicos` |
| Estoque de peças | `/pecas` |
| Ordens de serviço | `/ordens-servico` |
| Acesso do cliente | `/ordens-servico/{id}/acessos-publicos`, `/publico/ordens-servico/{numeroOs}` |
| Relatórios | `GET /relatorios/tempo-medio-execucao` |

Os contratos completos (campos, validações e respostas) estão no Swagger. O token público aparece **uma única vez**, na emissão. O banco guarda apenas o hash dele.

## Problemas comuns

| Sintoma | Causa e solução |
|---|---|
| `required variable JWT_SECRET is missing` | Falta o arquivo `.env`. Rode `cp .env.example .env` |
| `failed to connect to the docker API` | O Docker Desktop está fechado. Abra e aguarde o status "Engine running" |
| `port is already allocated` ou `ports are not available` | A porta está em uso. Mude `APP_PORT` ou `DB_PORT` no `.env` |
| `relation "..." already exists` ao subir | Sobrou um banco antigo de outra versão. Rode `docker compose down -v` e suba de novo (**apaga os dados**) |
| Login retorna 401 | Confira o JSON (`usuario` e `senha`, não `username` e `password`) e se os usuários foram definidos no `.env` antes da primeira execução |
| Mudei o `.env` e nada mudou | Os usuários só são criados se ainda não existirem. Para recriar do zero, use `docker compose down -v` |

## Estrutura do projeto

```
src/main/java/br/com/oficinatrack/
├── auth/              login, JWT e usuários
├── cliente/ veiculo/  cadastros
├── catalogoservicos/  catálogo de serviços
├── estoque/           peças, movimentações e baixa por OS
├── ordemservico/      OS, itens, orçamento, decisão e histórico de status
├── publico/           token de acesso e consulta pública do cliente
├── relatorios/        consultas gerenciais
└── shared/            configuração, exceções, validações e tratamento de erros HTTP
src/main/resources/db/migration/   migrations do Flyway
docs/                              diagramas, ADRs e mapeamento dos épicos
```

Cada módulo segue o mesmo formato:

```
<modulo>/
├── domain/                   regras e agregados (Java puro)
├── application/
│   ├── port/in/              casos de uso, commands e results
│   ├── port/out/             persistência, outros módulos, e-mail
│   └── service/              implementação dos casos de uso
└── adapter/
    ├── in/web/               controllers e DTOs HTTP
    └── out/persistence/      entidades JPA e repositórios (e out/<integração> para ACLs)
```

## Documentação DDD

A documentação de Domain-Driven Design (DDD)
contém os diagramas e mapeamentos utilizados
na modelagem do domínio do OficinaTrack.

- [Documentação DDD](./docs/ddd/diagramas.pdf)
- [Event Storming](./docs/ddd/Event%20Storming.pdf)
- [Linguagem Ubiqua](./docs/ddd/linguagem-ubiqua.md)
- [Fluxo de Ordem de Serviço](./docs/ordem-servico.md)

Arquitetura e código:

- [Mapa do código](./docs/mapa-do-codigo.md): onde fica cada rota, caso de uso, porta e adaptador
- [ADR 0001: arquitetura hexagonal](./docs/adr/0001-arquitetura-hexagonal.md)
- [Guia técnico dos épicos](./docs/Fluxo-api-mapeamento.md): planejamento da Fase 1

## Vídeo da entrega

Demonstração funcional do OficinaTrack,
apresentando suas principais funcionalidades,
fluxos de negócio e execução da API.

**Link:** [Assistir à demonstração](https://www.youtube.com/watch?v=-uwLU_ecIfA)
