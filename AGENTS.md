# AGENTS.md — EventIF

Arquivo de contexto obrigatório para qualquer chat/modelo que for trabalhar neste projeto.
**Leia integralmente antes de responder qualquer coisa. Não implemente nada sem confirmar a fase atual.**

## O que é o EventIF

Sistema web de gestão de eventos acadêmicos (semanas, congressos, jornadas) do IFCE Campus Fortaleza: divulgação de eventos, inscrição em atividades, controle de presença e emissão de certificados. Atende três perfis autenticados — **Participante**, **Organizador**, **Admin** — e um visitante anônimo. O trabalho exige **14 requisitos funcionais**, **7 regras de negócio**, **7 requisitos de segurança** e **10 telas Thymeleaf**, todos obrigatórios.

## Stack (decidida, não revisitar)

- Java 21 · Spring Boot 3.5.16 · Maven
- Spring MVC + Thymeleaf (SSR puro, **sem SPA/React**)
- Spring Data JPA + Hibernate
- Spring Security 6 (form login custom, BCrypt)
- PostgreSQL (dev/prod) · H2 (somente testes)
- Bootstrap 5.3 via CDN

## Decisões travadas

| Tema | Escolha |
|---|---|
| Lombok | **não usar** — getters/setters manuais |
| Formulários | **DTO** (Bean Validation no DTO, nunca entidade direta no controller) |
| Regra de negócio | **sempre no service**, nunca no controller nem na entidade |
| `cargaHoraria` da Atividade | `Integer` (horas inteiras) |
| `dataInicio`/`dataFim` do Evento | `LocalDate` |
| `inicio`/`fim` da Atividade | `LocalDateTime` |
| Nome de tabela | explícito e singular (`usuario`, `evento`, ...) |
| Extras alvo | EX01 (lista de espera), EX02 (sobreposição de horários), EX04 (JUnit) |

## Convenções de código (obrigatórias)

- `fetch = LAZY` em **todos** os `@ManyToOne` e `@OneToMany`
- `cascade` **apenas** em `Evento→Atividade` e `Atividade→Inscricao` (ambos com `orphanRemoval = true`)
- **Nunca** `cascade` em `@ManyToOne`
- `equals`/`hashCode` por `id` com null-check — crítico em `Usuario` (o campo `perfis` é `Set`)
- **Sem `toString`** em entidade (evita `LazyInitializationException` em log)
- `@Enumerated(EnumType.STRING)` **sempre** — nunca `ORDINAL`
- Bean Validation nos DTOs (`@NotBlank`, `@Email`, `@Positive`); na entidade só `nullable`/`unique`/`length`
- Flash attributes `mensagemSucesso` / `mensagemErro` após cada ação de escrita (RI03)
- Usuário autenticado vem do `Principal` (sessão), **nunca** de campo de formulário

## Estrutura de pacotes
br.edu.ifce.eventif
├── config SecurityConfig, DataInitializer, WebConfig
├── domain
│ ├── entity Usuario, Perfil, Categoria, Evento, Atividade, Inscricao, ListaEspera
│ └── enums StatusEvento, TipoAtividade, RoleNome
├── repository interfaces JpaRepository (inclui ListaEsperaRepository)
├── service regras de negócio (coração do projeto)
│ └── exception BusinessException, AcessoNegadoException
├── controller só orquestração + BindingResult
├── dto formulários com Bean Validation (inclui ListaEsperaDTO)
└── security UserDetailsService custom


## Onde está cada coisa

| Arquivo | Conteúdo |
|---|---|
| `README.md` | Instruções de execução + usuários de teste + link do vídeo (entregável) |
| `docs/ESPECIFICACAO.md` | Requisitos destilados do trabalho (fonte de verdade) |
| `docs/PROGRESSO.md` | Estado atual, checklist de fases, commits-chave |
| `docs/DOMINIO.md` | Referência das entidades |
| `docs/SEGURANCA.md` | Mapa RS01–RS07 → onde estão implementados |
| `docs/REGRAS_NEGOCIO.md` | Mapa RN01–RN07 + RL01–RL07 (RL07: promoção respeita EX02/duplicata) → classe/método |
| `docs/PROMPTS/prompt-NN.md` | Prompt de cada fase, arquivado |

## Armadilhas conhecidas (não cair de novo)

- `mappedBy` faltando ou trocado → Hibernate cria tabela de junção espúria
- `cascade` em `@ManyToOne` → deletar o filho apaga o pai (bug silencioso)
- `@Enumerated(ORDINAL)` → corrompe dados se o enum for reordenado
- `equals`/`hashCode` ausente em `Usuario` → authorities duplicadas no login
- Validação de negócio na entidade → viola RT01 (regra no service)
- `toString` em entidade com LAZY → `LazyInitializationException` em log
- **Admin não organiza eventos** (matriz de acesso do PDF). Rotas `/organizador/**` são `hasRole('ORGANIZADOR')` — admin também é barrado.
- RS05 (dono do evento) e RS06 (dono da inscrição): a checagem de dono vive **no service** e mapeia para **403**, não no controller
- Trocar `id` na URL de um recurso alheio deve resultar em **403** (não 404, não 500)
- **`ListaEspera` é entidade própria, não `status` de `Inscricao`.** Modelar como `status` quebraria `countByAtividadeId` (RN05) e todas as queries que assumem "estar em `Inscricao` = estar inscrito".
- **Promoção da lista de espera respeita EX02 e não duplica inscrição** (`InscricaoService.promoverDaListaDeEspera` faz `continue` em candidato que colide por horário ou já tem inscrição). Ignorar essas checagens corrompe o dado do participante.
- **`inscrever` retorna `boolean` desde a Fase 11** (`true` = inscrito; `false` = entrou em lista de espera). Controllers e testes devem tratar os dois caminhos; um `void` disfarçado perde o estado de "entrou na fila".

## Fluxo de fases

0 (esqueleto) → 1 (domínio + repos) → 2 (segurança) → 3 (cadastro/login) → 4 (admin: categorias + usuários) → 5 (eventos do organizador) → 6 (atividades + presença) → 7 (inscrições + testes EX04) → 8 (minhas inscrições + certificado) → 9 (refinamento UI) → 10 (seed + README + Docker) → 11 (extras — EX01, EX02, EX04; EX03 opcional, não implementado).

Fases 0–10 são obrigatórias. Fase 11 é opcional e só conta se o obrigatório estiver verde. Fase 11 foi concluída com EX01, EX02 e EX04; EX03 (certificado em PDF) ficou de fora por escopo.

## Projeto entregue

A tag `v1.0` marca a entrega final em 03/12/2026. A partir dela,
este AGENTS.md serve como referência histórica e para eventual
manutenção (Fase 11, correção pós-entrega).

Para retomar trabalho:
1. Ler `PROGRESSO.md` para o estado atual
2. Ler `RESUMO.md` para a rationale das decisões
3. Se for feature nova, tratar como Fase 11+ (não regride obrigatórias)

Se qualquer instrução colidir com este arquivo, **este arquivo vence**. Se colidir com o markdown com as regras do professor, o **do professor vence** — e o conflito deve ser apontado antes de codar.