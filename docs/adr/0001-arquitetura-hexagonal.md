# ADR 0001 — Arquitetura hexagonal por módulo

- **Status:** aceita
- **Data:** 2026-12-24
- **Contexto do épico:** Épico 11 — Refatoração (Clean Code + Clean Architecture/Hexagonal), exigido pela Fase 2 do Tech Challenge.

## Contexto

Na Fase 1, cada módulo seguia `api` / `application` / `domain` / `infra`, mas as dependências não apontavam só para dentro:

- 13 classes de domínio eram entidades JPA (`jakarta.persistence`).
- Services de aplicação recebiam DTOs da camada web e usavam repositórios Spring Data diretamente.
- `publico`, `relatorios` e os adaptadores ACL de `ordemservico` acessavam repositórios de outros módulos.
- Os nomes de pacote variavam (`infra`, `infrastructure`, `exceptions`, `mapper`).

## Decisão

Cada bounded context (`auth`, `catalogoservicos`, `cliente`, `estoque`, `ordemservico`, `publico`, `relatorios`, `veiculo`) passa a ter:

```
<modulo>/
  domain/                      regras, agregados, value objects, enums (Java puro)
  application/
    port/in/                   casos de uso (interfaces) + commands e results
    port/out/                  portas de saída (persistência, outros módulos, e-mail)
    service/                   implementação dos casos de uso
  adapter/
    in/web/                    controllers, DTOs HTTP, mapeamento DTO <-> command
    out/persistence/           entidades JPA, repositórios Spring Data, mapper entidade <-> domínio
    out/<integracao>/          ACL para outros módulos e serviços externos
```

Regras:

1. O domínio não depende de Spring, JPA, Hibernate, `application` nem `adapter`.
2. `application` depende só de `domain` e das próprias portas. Não conhece JPA, web nem adaptadores.
3. Controllers dependem de interfaces em `port/in`, nunca do service concreto.
4. Repositórios Spring Data só existem e só são usados em `adapter/out/persistence`.
5. Um módulo acessa outro apenas pelo `application/port/in` dele, por meio de um adaptador ACL próprio.
6. Nada de sufixos genéricos (`Impl`, `Helper`, `Util`, `Manager`) em classes escritas à mão.

## Concessões pragmáticas

- `@Transactional` e `@Service` ficam nos services de aplicação. Uma configuração manual de beans traria mais código sem ganho real neste projeto.
- `Page` e `Pageable` (`org.springframework.data.domain`, do spring-data-commons) podem aparecer em `application`, nunca em `domain`. Assim o JSON paginado e o contrato OpenAPI não mudam.
- As exceções de negócio de `shared` continuam Java puro e podem ser usadas pelo domínio. O `GlobalExceptionHandler` é adaptador web.

## Como a decisão é garantida

- `ArquiteturaTest` (ArchUnit) verifica as regras 1 a 6 em todo build. Durante o épico, as violações herdadas da Fase 1 ficaram congeladas e saíram módulo a módulo. Com o registro vazio, as regras foram descongeladas: hoje qualquer violação quebra o build.
- Duas regras extras travam o resultado: adaptadores de entrada não usam `application.service` (só `port/in`) e não existem mais pacotes `api`, `infra` ou `infrastructure`.
- `ContratoOpenApiIntegrationTest` compara o `/v3/api-docs` com `src/test/resources/contrato/openapi.json`. A refatoração não pode alterar o contrato. Uma mudança intencional exige `-Dcontrato.atualizar=true` e revisão do diff no PR.
- Cada módulo ganhou testes de caracterização por HTTP antes de ser refatorado. Eles fixam respostas, mensagens, versão do registro e concorrência no código antigo e continuam valendo depois.
- O gate JaCoCo de 80% de linhas continua. `**/adapter/**` fica fora da medição, como já acontecia com `api` e `infra`. Os adaptadores seguem cobertos pelos testes de integração.

## Decisões tomadas na execução

- **Corpo HTTP publicado da OS.** `OrdemServicoResult`, `StatusAtendimentoResult` e `OrcamentoPublicoResult` ficam em `ordemservico/application/port/in` e são serializados direto pelos controllers da oficina, do acesso público e do webhook. O módulo `publico` só pode usar a OS por `port/in`, e o JSON usa os enums de status da OS. Por isso esses records levam `@Schema(name=...)` com os nomes antigos, e o contrato OpenAPI não muda.
- **`publico` sem ACL própria.** Ele é a fachada do cliente para a OS: cuida do token e delega às portas de entrada da OS. Uma ACL de saída só copiaria os mesmos tipos. É exceção à regra 5, e a verificação de `port/in` continua valendo.
- **Decisão do orçamento é caso de uso da OS** (`DecidirOrcamentoUseCase`). A validação do token compara ids por consulta escalar e não carrega a OS antes do bloqueio pessimista. Assim a decisão sempre lê o estado mais recente.
- **Agregados com filhos.** O adaptador aplica o estado do domínio sobre a entidade gerenciada, sem `merge`. Ele sincroniza as coleções `orphanRemoval` por id, na mesma coleção, e confere a versão do registro antes de gravar.
- **Autenticação.** Login (`AutenticarUsuarioUseCase`) e leitura do JWT (`ValidarTokenUseCase`) ficam em serviços separados. Se o filtro JWT dependesse do `AuthenticationManager`, haveria ciclo de beans com a configuração que registra o filtro. O principal `UsuarioAutenticado` fica na persistência e expõe `getId()` para `@AuthenticationPrincipal(expression = "id")`.
- **`shared`.** As exceções de negócio seguem em `shared/exception` (Java puro). `GlobalExceptionHandler` e `ErroResponse` ficam em `shared/adapter/in/web`.

## Consequências

- Mais classes: entidade JPA, mapper e porta por agregado.
- O domínio pode ser testado sem Spring nem banco.
- Trocar a persistência ou expor outro canal de entrada não afeta domínio nem casos de uso.
- O esquema do banco não muda. Com `ddl-auto: validate`, os testes de integração provam que o mapeamento JPA continua igual.
