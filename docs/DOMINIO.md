# DOMINIO.md — EventIF

Referência das entidades JPA. Documentação de decisão — em conflito com o código, o código vence; em conflito com `docs/ESPECIFICACAO.md`, este vence.

## Diagrama de relacionamentos
Usuario 1 --- * Perfil (@ManyToMany via usuario_perfil)
Perfil * --- 1 Usuario (lado inverso, mappedBy = "perfis")

Categoria 1 --- * Evento (Evento.categoria)
Usuario 1 --- * Evento (organizador) (Evento.organizador)

Evento 1 --- * Atividade (Atividade.evento)
Atividade 1 --- * Inscricao (Inscricao.atividade)

Usuario 1 --- * Inscricao (Inscricao.usuario)

Atividade 1 --- * ListaEspera (ListaEspera.atividade)
Usuario 1 --- * ListaEspera (ListaEspera.usuario)


Cardinalidades efetivas: `Usuario 0..* Perfil`, `Perfil 0..* Usuario`, `Categoria 1..* Evento`, `Usuario 1..* Evento`, `Evento 0..* Atividade`, `Atividade 0..* Inscricao`, `Usuario 0..* Inscricao`, `Atividade 0..* ListaEspera`, `Usuario 0..* ListaEspera`.

## Entidades

### `Usuario`

**Tabela:** `usuario`

**Campos**

| Campo | Tipo Java | Coluna no banco | Anotações relevantes |
|---|---|---|---|
| id | `Long` | `id` | `@Id`, `@GeneratedValue(IDENTITY)` |
| nome | `String` | `nome` | `@Column(nullable = false, length = 120)` |
| email | `String` | `email` | `@Column(nullable = false, unique = true, length = 150)` |
| senha | `String` | `senha` | `@Column(nullable = false, length = 100)` — hash BCrypt |
| ativo | `boolean` | `ativo` | `@Column(nullable = false)`, default `true` |

**Relacionamentos**

| Campo | Alvo | Cardinalidade | Fetch | Cascade | mappedBy / JoinColumn |
|---|---|---|---|---|---|
| perfis | `Perfil` | N:N | LAZY | — | `@JoinTable` `usuario_perfil` (`usuario_id`, `perfil_id`) |

**Decisões e justificativas**

- `equals`/`hashCode` por `id` com null-check porque `perfis` é `Set<Perfil>`: sem isso, `HashSet` e `UserDetails.getAuthorities()` produzem authorities duplicadas no login.
- `@JoinTable` explícita (nome + colunas) em vez de deixar o Hibernate deduzir: evita que o nome da tabela de junção mude entre versões, e mantém o schema legível e nomeado como o resto do projeto.
- `perfis` como `HashSet` (e não `List`) porque a semântica é de conjunto de roles sem duplicatas; reflete diretamente a matriz de acesso do PDF.
- Sem `cascade` em `perfis`: `Perfil` é entidade de referência compartilhada por vários usuários; apagar um usuário não pode apagar o perfil.
- O `findByEmail` do `UsuarioRepository` usa `@EntityGraph(attributePaths = "perfis")` para forçar o carregamento dos perfis na mesma query, evitando `LazyInitializationException` no `UsuarioDetailsService`. Sem essa anotação, o login com credenciais corretas falha em runtime.

---

### `Perfil`

**Tabela:** `perfil`

**Campos**

| Campo | Tipo Java | Coluna no banco | Anotações relevantes |
|---|---|---|---|
| id | `Long` | `id` | `@Id`, `@GeneratedValue(IDENTITY)` |
| nome | `String` | `nome` | `@Column(nullable = false, unique = true, length = 50)` — ex.: `ROLE_PARTICIPANTE` |

**Relacionamentos**

| Campo | Alvo | Cardinalidade | Fetch | Cascade | mappedBy / JoinColumn |
|---|---|---|---|---|---|
| usuarios | `Usuario` | N:N | LAZY | — | `mappedBy = "perfis"` |

**Decisões e justificativas**

- `mappedBy = "perfis"` porque o lado dono da associação N:N é `Usuario` (que declara `@JoinTable`); sem `mappedBy` o Hibernate criaria uma segunda tabela de junção espúria.
- `nome` como `String` (e não `@Enumerated`) porque o PDF define `perfil.nome` textual; o enum `RoleNome` é conveniência de código, não coluna.

---

### `Categoria`

**Tabela:** `categoria`

**Campos**

| Campo | Tipo Java | Coluna no banco | Anotações relevantes |
|---|---|---|---|
| id | `Long` | `id` | `@Id`, `@GeneratedValue(IDENTITY)` |
| nome | `String` | `nome` | `@Column(nullable = false, unique = true, length = 80)` |

**Relacionamentos**

| Campo | Alvo | Cardinalidade | Fetch | Cascade | mappedBy / JoinColumn |
|---|---|---|---|---|---|
| eventos | `Evento` | 1:N | LAZY | — | `mappedBy = "categoria"` |

**Decisões e justificativas**

- **Sem `cascade` em `eventos`**: apagar uma categoria não deve apagar os eventos vinculados (regra de integridade e de negócio — evento tem organizador, inscrições e certificados). O admin que apagar categoria com eventos deve ser bloqueado na Fase 4 pela camada de serviço, não pelo ORM.
- `mappedBy = "categoria"` porque o lado dono da FK é `Evento.categoria`.

---

### `Evento`

**Tabela:** `evento`

**Campos**

| Campo | Tipo Java | Coluna no banco | Anotações relevantes |
|---|---|---|---|
| id | `Long` | `id` | `@Id`, `@GeneratedValue(IDENTITY)` |
| titulo | `String` | `titulo` | `@Column(nullable = false, length = 150)` |
| descricao | `String` | `descricao` | `@Column(columnDefinition = "TEXT")` |
| local | `String` | `local` | `@Column(length = 200)` |
| dataInicio | `LocalDate` | `data_inicio` | `@Column(nullable = false)` |
| dataFim | `LocalDate` | `data_fim` | `@Column(nullable = false)` |
| status | `StatusEvento` | `status` | `@Enumerated(STRING)`, `@Column(nullable = false)` |

**Relacionamentos**

| Campo | Alvo | Cardinalidade | Fetch | Cascade | mappedBy / JoinColumn |
|---|---|---|---|---|---|
| organizador | `Usuario` | N:1 | LAZY | — | `@JoinColumn("organizador_id", nullable = false)` |
| categoria | `Categoria` | N:1 | LAZY | — | `@JoinColumn("categoria_id", nullable = false)` |
| atividades | `Atividade` | 1:N | LAZY | `ALL` + `orphanRemoval` | `mappedBy = "evento"` |

**Decisões e justificativas**

- `dataInicio`/`dataFim` como `LocalDate` porque o PDF trata o período do evento em granularidade de dia (semanas, congressos); hora é atributo de `Atividade.inicio`/`fim`, não do evento.
- `cascade = ALL` + `orphanRemoval = true` em `atividades` porque `Evento` é dono do ciclo de vida das suas atividades: remover uma atividade da lista (ou apagar o evento) deve remover as atividades, e `orphanRemoval` garante que a remoção via `list.remove(atividade)` chegue ao banco.
- **Sem `cascade` em `organizador` e `categoria`**: são entidades de referência independentes — deletar um evento não pode deletar o usuário organizador nem a categoria; o vínculo é puramente referencial (`@ManyToOne`).
- `status` como `@Enumerated(STRING)` (nunca `ORDINAL`) para sobreviver a reordenações do enum sem corromper dados.

---

### `Atividade`

**Tabela:** `atividade`

**Campos**

| Campo | Tipo Java | Coluna no banco | Anotações relevantes |
|---|---|---|---|
| id | `Long` | `id` | `@Id`, `@GeneratedValue(IDENTITY)` |
| titulo | `String` | `titulo` | `@Column(nullable = false, length = 150)` |
| tipo | `TipoAtividade` | `tipo` | `@Enumerated(STRING)`, `@Column(nullable = false)` |
| ministrante | `String` | `ministrante` | `@Column(length = 150)` |
| inicio | `LocalDateTime` | `inicio` | `@Column(nullable = false)` |
| fim | `LocalDateTime` | `fim` | `@Column(nullable = false)` |
| cargaHoraria | `Integer` | `carga_horaria` | `@Column(nullable = false)` |
| vagas | `Integer` | `vagas` | `@Column(nullable = false)` |

**Relacionamentos**

| Campo | Alvo | Cardinalidade | Fetch | Cascade | mappedBy / JoinColumn |
|---|---|---|---|---|---|
| evento | `Evento` | N:1 | LAZY | — | `@JoinColumn("evento_id", nullable = false)` |
| inscricoes | `Inscricao` | 1:N | LAZY | `ALL` + `orphanRemoval` | `mappedBy = "atividade"` |

**Decisões e justificativas**

- `inicio`/`fim` como `LocalDateTime` porque atividades têm horário de início e término dentro do período do evento — necessário para RN02 (fim > inicio e dentro do período) e para EX02 (sobreposição de horários).
- `cascade = ALL` + `orphanRemoval = true` em `inscricoes` porque `Atividade` é dona do ciclo de vida das inscrições: apagar uma atividade deve apagar suas inscrições; remover uma inscrição da coleção deve refletir no banco.
- `cargaHoraria` como `Integer` (horas inteiras) porque é o que o PDF e o certificado consomem; `BigDecimal` complicaria somas e formatação sem ganho real.
- **Sem `cascade` em `evento`**: `Atividade` não é dona do evento — a hierarquia de ciclo de vida é `Evento → Atividade → Inscricao`, nunca no sentido inverso.

---

### `Inscricao`

**Tabela:** `inscricao`

**Campos**

| Campo | Tipo Java | Coluna no banco | Anotações relevantes |
|---|---|---|---|
| id | `Long` | `id` | `@Id`, `@GeneratedValue(IDENTITY)` |
| dataHora | `LocalDateTime` | `data_hora` | `@Column(nullable = false)` |
| presente | `boolean` | `presente` | `@Column(nullable = false)`, default `false` |

**Relacionamentos**

| Campo | Alvo | Cardinalidade | Fetch | Cascade | mappedBy / JoinColumn |
|---|---|---|---|---|---|
| usuario | `Usuario` | N:1 | LAZY | — | `@JoinColumn("usuario_id")`, `optional = false` |
| atividade | `Atividade` | N:1 | LAZY | — | `@JoinColumn("atividade_id")`, `optional = false` |

**Decisões e justificativas**

- `@Table` explícito com `uniqueConstraint` nomeada (`uk_inscricao_usuario_atividade`, colunas `usuario_id`, `atividade_id`) porque RN04 (não duplicar inscrição) precisa de garantia no banco, não só checagem no service: janela de corrida entre `existsBy...` e `save` ainda resulta em erro previsível de constraint, não em dado duplicado.
- O nome `uk_inscricao_usuario_atividade` segue a convenção `<tipo>_<tabela>_<colunas>` do projeto — aparece no `\d inscricao` do Postgres, no teste e em eventuais migrations futuras com o mesmo identificador.
- **Sem `cascade` em `usuario` e `atividade`**: são `@ManyToOne` para entidades de referência. Cascadear aqui apagaria usuário/atividade ao apagar uma inscrição — bug silencioso clássico.
- `presente` como `boolean` primitivo com default `false` porque RN07 e o certificado só consideram presença confirmada; o estado "não marcado" e "ausente" coincidem.

---

### `ListaEspera`

**Tabela:** `lista_espera`

**Campos**

| Campo | Tipo Java | Coluna no banco | Anotações relevantes |
|---|---|---|---|
| id | `Long` | `id` | `@Id`, `@GeneratedValue(IDENTITY)` |
| dataHora | `LocalDateTime` | `data_hora` | `@Column(nullable = false)` — instante de entrada na fila; é o critério de ordenação FIFO |
| posicao | `Integer` | `posicao` | `@Column(nullable = false)` — posição ordinal na fila no momento da entrada; ver nota abaixo |

**Relacionamentos**

| Campo | Alvo | Cardinalidade | Fetch | Cascade | mappedBy / JoinColumn |
|---|---|---|---|---|---|
| usuario | `Usuario` | N:1 | LAZY | — | `@JoinColumn("usuario_id", nullable = false)` |
| atividade | `Atividade` | N:1 | LAZY | — | `@JoinColumn("atividade_id", nullable = false)` |

**Decisões e justificativas**

- **Entidade nova em vez de campo `status` em `Inscricao`.** Preserva a semântica atual de `Inscricao` ("está inscrito") e não quebra RN05 — `inscricaoRepository.countByAtividadeId(...)` continua contando apenas inscritos confirmados. Um `status` em `Inscricao` obrigaria a reescrever todas as queries de RN05/RN06/RS06 com filtro adicional e abriria a porta para duplicidade (mesmo usuário com duas linhas de status diferentes na mesma atividade).
- **`@ManyToOne` sem cascade** em `usuario` e `atividade`: são entidades de referência; deletar uma lista de espera não pode deletar o usuário nem a atividade, e deletar o usuário/atividade não deve recair no ORM (a exclusão de atividade é tratada em cascade no lado da `Atividade`, ver nota de cascade delete abaixo).
- **`unique (usuario_id, atividade_id)`** como defesa em profundidade contra race no `inscrever`: entre o `existsByUsuarioIdAndAtividadeId` e o `save`, uma janela de concorrência poderia inserir duas linhas em lista para o mesmo par. A constraint garante erro previsível em vez de dado duplicado — mesmo padrão adotado em `uk_inscricao_usuario_atividade`.
- **Ordenação da fila por `dataHora` (chegada).** A promoção usa `findByAtividadeIdOrderByDataHoraAsc(atividadeId)`; o primeiro elemento é o próximo a ser promovido. O campo `posicao` é preenchido no momento da entrada e serve como snapshot da posição — a posição "viva" exibida ao participante (`posicaoListaEspera` no DTO de detalhe do evento) é derivada da posição do usuário na lista ordenada por `dataHora`, não lida diretamente da coluna. A coluna existe para rastreabilidade histórica e ordenação determinística em empates de `dataHora` no nível de segundo.
- **Cascade delete quando a atividade é excluída.** A exclusão de uma `Atividade` deve remover suas linhas de `lista_espera` associadas (não faz sentido manter candidatos numa fila de atividade inexistente). Isso é garantido no lado da `Atividade` via `cascade = ALL` + `orphanRemoval = true` na coleção `listasEspera`, análogo ao tratamento dado a `inscricoes`.

## Enums

| Enum | Constantes | Uso |
|---|---|---|
| `StatusEvento` | `RASCUNHO`, `PUBLICADO`, `ENCERRADO` | Campo `Evento.status`, persistido como `VARCHAR` (`@Enumerated(STRING)`). Base de RN03 (inscrição só em evento `PUBLICADO`) e RN07 (certificado só em `ENCERRADO`). |
| `TipoAtividade` | `PALESTRA`, `MINICURSO`, `OFICINA` | Campo `Atividade.tipo`, persistido como `VARCHAR`. Usado na listagem/detalhe e na filtragem visual. |
| `RoleNome` | `ROLE_PARTICIPANTE`, `ROLE_ORGANIZADOR`, `ROLE_ADMIN` | **Não vai ao banco como enum.** Conveniência de código usada em `DataInitializer` (nomes dos perfis), `UserDetailsService` (montagem de authorities) e `@PreAuthorize`/`SecurityConfig`. `Perfil.nome` continua `String` com exatamente esses valores. |

**Nenhum enum novo foi criado na Fase 11.** A entidade `ListaEspera` usa apenas `LocalDateTime` e referências (`@ManyToOne`) — não há estado a representar como enum.

## Constraints e índices no banco

| Objeto | Tabela | Colunas | Origem no código |
|---|---|---|---|
| `uk_inscricao_usuario_atividade` (unique) | `inscricao` | `usuario_id`, `atividade_id` | `Inscricao.@Table(uniqueConstraints=...)` |
| `uk_lista_espera_usuario_atividade` (unique) | `lista_espera` | `usuario_id`, `atividade_id` | `ListaEspera.@Table(uniqueConstraints=...)` |
| `uk_usuario_email` (índice único) | `usuario` | `email` | `Usuario.email` (`@Column(unique = true)`) |
| `uk_perfil_nome` (índice único) | `perfil` | `nome` | `Perfil.nome` (`@Column(unique = true)`) |
| `uk_categoria_nome` (índice único) | `categoria` | `nome` | `Categoria.nome` (`@Column(unique = true)`) |
| FK `fk_usuario_perfil_usuario` | `usuario_perfil` | `usuario_id` → `usuario.id` | `Usuario.@JoinTable(joinColumns=...)` |
| FK `fk_usuario_perfil_perfil` | `usuario_perfil` | `perfil_id` → `perfil.id` | `Usuario.@JoinTable(inverseJoinColumns=...)` |
| FK `fk_evento_organizador` | `evento` | `organizador_id` → `usuario.id` | `Evento.organizador` |
| FK `fk_evento_categoria` | `evento` | `categoria_id` → `categoria.id` | `Evento.categoria` |
| FK `fk_atividade_evento` | `atividade` | `evento_id` → `evento.id` | `Atividade.evento` |
| FK `fk_inscricao_usuario` | `inscricao` | `usuario_id` → `usuario.id` | `Inscricao.usuario` |
| FK `fk_inscricao_atividade` | `inscricao` | `atividade_id` → `atividade.id` | `Inscricao.atividade` |
| FK `fk_lista_espera_usuario` | `lista_espera` | `usuario_id` → `usuario.id` | `ListaEspera.usuario` |
| FK `fk_lista_espera_atividade` | `lista_espera` | `atividade_id` → `atividade.id` | `ListaEspera.atividade` |
| Admin padrão (dado de seed) | usuario | email=admin@eventif.local | DataInitializer |

Não é constraint, é dado criado na subida com @Profile('!test'), necessário para o primeiro login do sistema.

Contagem de FKs: 9 (2 na tabela de junção `usuario_perfil`, 2 em `evento`, 1 em `atividade`, 2 em `inscricao`, 2 em `lista_espera`).

## O que NÃO foi mapeado e por quê

- **Certificado não é entidade.** É view derivada de `Inscricao` com `presente = true` sobre evento `ENCERRADO` (RF14/RN07). Persistir seria duplicar estado e criar divergência entre inscrição e certificado.
- **Sem validação de negócio na entidade.** RN01–RN07 vivem no `service` (RT01). Bean Validation fica nos DTOs; nas entidades só `nullable`/`unique`/`length`. `@AssertTrue` em `Evento`/`Atividade` violaria a separação.
- **Sem `toString` em nenhuma entidade.** Evita `LazyInitializationException` em logs e chamadas acidentais fora da transação; `id` já cobre o caso de depuração.
- **Sem `cascade` em `@ManyToOne`.** Só `Evento → Atividade` e `Atividade → Inscricao` têm `cascade = ALL`, e mesmo assim no lado `@OneToMany` (dono do ciclo de vida). Cascadear `@ManyToOne` apagaria o pai ao apagar o filho — bug silencioso.
- **Sem tabela `certificado`, `presenca`.** Presença é `Inscricao.presente`; certificado é view derivada.
- **Lista de espera NÃO é estado de `Inscricao`** — é entidade própria (`ListaEspera`), para não reescrever as queries de RN05/RN06/RS06 que dependem da semântica de `Inscricao` ("está inscrito").

## Como validar

- **No banco:** rodar os 8 blocos de `docs/verificacao-banco.sql` no Postgres (`eventif`). Cada bloco confirma uma tabela/constraint/FK descrita acima. Não duplicar o SQL aqui.
- **No código:** `DominioSmokeTest` (`@DataJpaTest`, profile `test`) autowira os 7 repositórios (`UsuarioRepository`, `PerfilRepository`, `CategoriaRepository`, `EventoRepository`, `AtividadeRepository`, `InscricaoRepository`, `ListaEsperaRepository`) e chama `count()` — quebra se o mapeamento estiver quebrado ou o `EntityManagerFactory` não subir.
- **Antes do commit:** `mvn clean test-compile` + `mvn test` verdes; `\d inscricao` no Postgres deve mostrar `uk_inscricao_usuario_atividade`; `\d lista_espera` deve mostrar `uk_lista_espera_usuario_atividade`.

A consistência do mapeamento também é verificada indiretamente pelo `SegurancaSmokeTest` (Fase 2), que sobe o contexto Spring completo com H2 e checa a autorização por URL — se o mapeamento de `Usuario.perfis` estivesse errado, o login falharia antes do teste passar. O seed do `DataInitializer` (3 perfis + admin) prova na prática que a `@ManyToMany` Usuario↔Perfil aceita inserções.