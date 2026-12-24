# Mapa do código

Onde cada parte do OficinaTrack está no código depois da refatoração para arquitetura hexagonal (Épico 11). Os motivos das escolhas estão no [ADR 0001](adr/0001-arquitetura-hexagonal.md).

Este documento descreve o código implementado. O [guia técnico dos épicos](Fluxo-api-mapeamento.md) é o planejamento da Fase 1, e alguns nomes de classe lá propostos não existem.

## Como uma requisição atravessa as camadas

```
HTTP ──> adapter/in/web        controller e DTO HTTP: valida o corpo e monta o command
           │
           ▼
         application/port/in   interface do caso de uso (o controller só conhece esta)
           │
           ▼
         application/service   implementação: carrega o agregado, aplica a regra, grava
           │        │
           │        ▼
           │      domain        regras e agregados em Java puro
           ▼
         application/port/out  o que o caso de uso precisa do mundo externo
           │
           ▼
         adapter/out/...       JPA, JDBC, JWT, e-mail, ou outro módulo por port/in
```

Exemplo: `POST /ordens-servico/{id}/finalizacoes` chega ao `OrdemServicoController`, que chama `GerenciarOrdensServicoUseCase.finalizar`. A chamada é implementada por `OrdemServicoService`, que:

1. carrega a `OrdemServico` pela `OrdemServicoRepositoryPort`;
2. chama `finalizar()` no domínio;
3. grava a OS pelo `OrdemServicoPersistenceAdapter`;
4. avisa o cliente pela `NotificacaoClientePort`, implementada pelo `EmailNotificacaoAdapter`.

## Módulos

### auth: login e JWT

| Camada | Classes |
|---|---|
| Rotas | `POST /auth/login` em `AuthController` |
| Casos de uso | `AutenticarUsuarioUseCase` em `AutenticacaoService`; `ValidarTokenUseCase` em `ValidacaoDeTokenService` |
| Domínio | `Usuario`, `Role` |
| Portas de saída | `VerificacaoDeCredenciaisPort` em `CredenciaisAdapter` (AuthenticationManager); `TokenPort` em `JwtTokenAdapter` |
| Persistência | `UsuarioJpaEntity`, `UsuarioJpaRepository`, `UsuarioDetailsAdapter` (UserDetailsService), `UsuarioAutenticado` (principal com `getId()`), `DataSeeder` |
| Segurança HTTP | `adapter/in/web/security`: `SecurityConfig`, `JwtAuthenticationFilter`, `WebhookApiKeyFilter` |

Login e validação do token ficam em serviços separados. O filtro JWT não pode depender do `AuthenticationManager`, criado pela mesma configuração que registra o filtro.

### cliente

| Camada | Classes |
|---|---|
| Rotas | `/clientes` em `ClienteController` |
| Casos de uso | `GerenciarClientesUseCase`, `ConsultarClientesUseCase` em `ClienteService` |
| Domínio | `Cliente`, `TipoPessoa` |
| Portas de saída | `ClienteRepositoryPort` em `ClientePersistenceAdapter` |

### veiculo

| Camada | Classes |
|---|---|
| Rotas | `/veiculos` em `VeiculoController` |
| Casos de uso | `GerenciarVeiculosUseCase`, `ConsultarVeiculosUseCase` em `VeiculoService` |
| Domínio | `Veiculo`, `Placa` (placa antiga e Mercosul equivalentes) |
| Portas de saída | `VeiculoRepositoryPort` em `VeiculoPersistenceAdapter`; `CadastroDeClientesPort` em `CadastroDeClientesAdapter` → `cliente.ConsultarClientesUseCase` |

### catalogoservicos

| Camada | Classes |
|---|---|
| Rotas | `/servicos` em `ServicoController` |
| Casos de uso | `GerenciarServicosUseCase`, `ConsultarServicosUseCase` em `ServicoService` |
| Domínio | `Servico` |
| Portas de saída | `ServicoRepositoryPort` em `ServicoPersistenceAdapter` |

### estoque

| Camada | Classes |
|---|---|
| Rotas | `/pecas` em `PecaController` |
| Casos de uso | `GerenciarPecasUseCase`, `ConsultarPecasUseCase` em `PecaService`; `BaixarEstoqueUseCase` em `BaixaEstoqueService` |
| Domínio | `Peca`, `MovimentacaoEstoque`, `TipoMovimentacao`, `Origem`, `EstoqueInsuficienteException`, `PecaNaoEncontradaException` |
| Portas de saída | `PecaRepositoryPort` em `PecaPersistenceAdapter`; `MovimentacaoEstoqueRepositoryPort` em `MovimentacaoEstoquePersistenceAdapter` |

A baixa por OS trava as peças com bloqueio pessimista em ordem de id. Ela é atômica: ou todas as peças baixam, ou nenhuma.

### ordemservico

| Camada | Classes |
|---|---|
| Rotas | `/ordens-servico` em `OrdemServicoController` (abertura, abertura completa, diagnóstico, itens, orçamento, envio, finalização, entrega, cancelamento, consulta, listagem, histórico) |
| Casos de uso | `GerenciarOrdensServicoUseCase`, `ConsultarOrdensServicoUseCase` em `OrdemServicoService`; `AbrirOrdemServicoUseCase` em `AberturaCompletaService`; `DecidirOrcamentoUseCase` em `DecisaoOrcamentoService`; `ConsultarAtendimentoUseCase` em `AtendimentoService` |
| Domínio | `OrdemServico` (agregado), `Orcamento`, `ItemServicoOrdem`, `ItemPecaOrdem`, `HistoricoStatusOrdemServico`, `StatusOrdemServico`, `StatusOrcamento` |
| Persistência | `OrdemServicoRepositoryPort` em `OrdemServicoPersistenceAdapter` |
| ACL para outros módulos | `ClienteVeiculoPort` em `adapter/out/cliente/ClienteVeiculoAdapter` → `cliente.ConsultarClientesUseCase`, `veiculo.ConsultarVeiculosUseCase`; `CatalogoServicoPort` em `adapter/out/catalogo/CatalogoServicoAdapter` → `catalogoservicos.ConsultarServicosUseCase`; `EstoquePort` em `adapter/out/estoque/EstoqueAdapter` → `estoque.ConsultarPecasUseCase`, `estoque.BaixarEstoqueUseCase` |
| Notificação | `NotificacaoClientePort` em `adapter/out/email/EmailNotificacaoAdapter` |

O JSON devolvido pela OS (`OrdemServicoResult`, `StatusAtendimentoResult`, `OrcamentoPublicoResult`) fica em `application/port/in`. Os controllers da oficina e do módulo `publico` usam o mesmo JSON. `@Schema(name=...)` preserva os nomes do contrato OpenAPI.

A listagem sem filtro de status:
- ordena por prioridade: execução, aguardando aprovação, orçamento recusado, diagnóstico e recebida;
- dentro de cada status, mostra a mais antiga primeiro;
- omite finalizadas, entregues e canceladas. Elas continuam no banco.

### publico: acesso do cliente e webhook

| Camada | Classes |
|---|---|
| Rotas | `/ordens-servico/{ordemId}/acessos-publicos` em `AcessoPublicoController` (emitir e revogar token); `/publico/ordens-servico/{numeroOs}` em `ConsultaPublicaController` (status, orçamento, decisão); `/webhooks/ordens-servico/{numeroOs}` em `WebhookOrcamentoController` (decisão externa, com `X-Webhook-Key`) |
| Casos de uso | `GerenciarAcessosPublicosUseCase` em `AcessoPublicoService` → `ordemservico.ConsultarOrdensServicoUseCase`; `ConsultaPublicaUseCase` em `ConsultaPublicaService` → `ordemservico.ConsultarAtendimentoUseCase`, `ordemservico.DecidirOrcamentoUseCase` |
| Domínio | `AcessoPublicoOrdemServico` (guarda só o hash do token) |
| Portas de saída | `AcessoPublicoRepositoryPort` em `AcessoPublicoPersistenceAdapter` |

### relatorios

| Camada | Classes |
|---|---|
| Rotas | `/relatorios` em `RelatorioController` |
| Casos de uso | `ConsultarRelatoriosUseCase` em `RelatorioService` |
| Portas de saída | `IndicadoresDeExecucaoPort` em `IndicadoresDeExecucaoJdbcAdapter` (consulta SQL direta) |

### shared

| Pacote | Conteúdo |
|---|---|
| `shared/exception` | Exceções de negócio em Java puro: `RegraDeNegocioException`, `RecursoNaoEncontradoException`, `ConflitoException`, `CredencialPublicaException` |
| `shared/adapter/in/web` | `GlobalExceptionHandler` e `ErroResponse`: transformam as exceções em respostas HTTP |
| `shared/validation` | `@CpfCnpj` e `DocumentoFiscal` (CPF e CNPJ, inclusive alfanumérico) |
| `shared/config` | OpenAPI e Swagger |

## Dependências entre módulos

Um módulo só chama outro pela interface `application/port/in` do outro módulo.

```
ordemservico ──> cliente, veiculo, catalogoservicos, estoque   (por adaptadores ACL em adapter/out)
veiculo      ──> cliente                                        (CadastroDeClientesAdapter)
publico      ──> ordemservico                                   (nos serviços de aplicação)
todos        ──> shared
```

## O que o build garante

| Verificação | Onde |
|---|---|
| Regras da arquitetura | `src/test/java/.../arquitetura/ArquiteturaTest.java`: domínio sem framework, aplicação sem adaptadores, controllers só com `port/in`, repositórios só na persistência, módulos só por `port/in`, sem sufixos `Impl`/`Helper`/`Util`/`Manager`, sem pacotes `api`/`infra`/`infrastructure` |
| Contrato da API | `ContratoOpenApiIntegrationTest` compara `/v3/api-docs` com `src/test/resources/contrato/openapi.json` |
| Comportamento | Testes de caracterização escritos antes da refatoração e mantidos depois: `PecaCaracterizacaoIntegrationTest`, `OrdemServicoCaracterizacaoIntegrationTest`, `AutenticacaoCaracterizacaoIntegrationTest` |
| Cobertura | JaCoCo com mínimo de 80% de linhas em domínio e aplicação. Adaptadores ficam fora da medição; os testes de integração os exercitam |
