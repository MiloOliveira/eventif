<!-- docs/REGRAS_NEGOCIO.md -->
# REGRAS_NEGOCIO.md — EventIF

Mapa de RN01 a RN07. Toda regra de negócio vive na camada service (RT01). Em conflito com o código, o código vence.

RN01 implementada (Fase 3). RN02 completa (Fase 5 evento + Fase 6 atividade). RN03–RN06 completas (Fase 7). RN07 completa (Fase 8). Regras locais implementadas até RL07 (Fase 11).

## Tabela mestre

| RN | Descrição curta | Status | Onde implementada | Coberta por teste |
|---|---|---|---|---|
| RN01 | Email do usuário é único | ✅ | `UsuarioService.cadastrar` + `Usuario.email` (`unique = true`) | `UsuarioServiceTest.cadastrarComEmailDuplicadoLancaBusinessException` · `UsuarioServiceTest.cadastrarComEmailEmCaixaAltaNormalizaParaMinusculas` |
| RN02 | Evento: `dataFim >= dataInicio`; atividade: `fim > inicio` e dentro do período do evento | ✅ | `EventoService.validarDatas` + `EventoForm.isDatasValidas` (evento); `AtividadeService.validarIntervalo` + `AtividadeForm.isIntervaloValido` (atividade) | `EventoServiceTest.criarComDataFimAntesDeDataInicio...` + `AtividadeServiceTest.criarComFimAntesDoInicio...` + `AtividadeServiceTest.criarComAtividadeForaDoPeriodo...` |
| RN03 | Só aceita inscrição em atividade de evento `PUBLICADO` | ✅ | `InscricaoService.inscrever` (passo c) | `InscricaoServiceTest.inscreverEmEventoRascunhoLancaBusinessException` · `InscricaoServiceTest.inscreverEmEventoEncerradoLancaBusinessException` |
| RN04 | Participante não pode se inscrever duas vezes na mesma atividade | ✅ | `InscricaoService.inscrever` (passo d + catch `DataIntegrityViolationException`) + `uk_inscricao_usuario_atividade` | `InscricaoServiceTest.inscreverDuplicadoLancaBusinessException` |
| RN05 | Sem inscrição em atividade com vagas esgotadas (→ lista de espera na Fase 11) | ✅ | `InscricaoService.inscrever` (lista de espera quando `count >= vagas`) + `InscricaoService.cancelar` → `promoverDaListaDeEspera` | `InscricaoServiceTest.inscreverComVagasEsgotadasEntraNaListaDeEspera` · `InscricaoServiceTest.cancelarPromovePrimeiroDaListaDeEspera` |
| RN06 | Cancelamento só antes do início da atividade | ✅ | `InscricaoService.cancelar` (passo c) | `InscricaoServiceTest.cancelarAntesDoInicioSucesso` · `InscricaoServiceTest.cancelarAposInicioLancaBusinessException` |
| RN07 | Certificado só para evento `ENCERRADO` e com presença em ≥ 1 atividade | ✅ | `CertificadoService.gerar` | `CertificadoServiceTest` (5 métodos: evento inexistente, evento não encerrado, rascunho, sem presença, caminho feliz) |
| RL01 | Nome único de categoria | ✅ | CategoriaService.criar/editar | CategoriaServiceTest.criarComNomeDuplicadoLancaBusinessException |
| RL02 | Categoria com eventos não exclui | ✅ | CategoriaService.excluir | CategoriaServiceTest.excluirCategoriaComEventosLancaBusinessException |
| RL03 | Admin não vira organizador | ✅ | UsuarioService.concederOrganizador | UsuarioServiceTest.concederOrganizadorEmUsuarioAdminLancaBusinessException |
| RL04 | Organizador com eventos não rebaixa | ✅ | UsuarioService.removerOrganizador | UsuarioServiceTest.removerOrganizadorComEventosLancaBusinessException |
| RL05 | Promoção é aditiva | ✅ | UsuarioService.concederOrganizador | (coberto indiretamente por UsuarioServiceTest) |
| RL06 | Evento publicado excluído vira CANCELADO | ✅ | EventoService.excluir | EventoServiceTest.excluirPublicadoFazSoftDeleteParaCancelado |
| RL07 | Promoção da lista de espera respeita EX02 e não duplica inscrição | ✅ | `InscricaoService.promoverDaListaDeEspera` | `InscricaoServiceTest.cancelarPromovePrimeiroDaListaDeEspera` (+ comportamento de skip via `continue` no laço) |

## Detalhamento

### RN01 — Email único ✅

**Descrição:** duas contas não podem ter o mesmo email.

**Onde implementada (defesa em profundidade):**
- **Banco:** `Usuario.email` com `@Column(unique = true)` — o schema rejeita duplicata mesmo que o service falhe.
- **Service:** `UsuarioService.cadastrar` chama `existsByEmail` antes de salvar e lança `BusinessException` com mensagem amigável.
- **Service (rede de segurança):** `DataIntegrityViolationException` é capturada e relançada como `BusinessException` — cobre race condition entre dois cadastros simultâneos.

**Normalização:** o email é convertido para minúsculas e sofre trim antes de qualquer verificação. Sem isso, `Admin@x.com` e `admin@x.com` coexistiriam.

**Como testar:**
- Unitário: `UsuarioServiceTest.cadastrarComEmailDuplicadoLancaBusinessException`
- Unitário: `UsuarioServiceTest.cadastrarComEmailEmCaixaAltaNormalizaParaMinusculas`
- Manual: submeter `/cadastro` com email já existente → mensagem "Já existe uma conta com este email" no campo email

**O que NÃO fazer:**
- Validar duplicidade no controller (viola RT01).
- Confiar só no `unique` do banco — a mensagem que o Postgres devolve é ilegível para o usuário.
- Esquecer o `toLowerCase()` — o `unique` é case-sensitive.

---

### RN02 — Datas ✅

**Descrição:** evento `dataFim >= dataInicio`; atividade `fim > inicio`
**e** dentro do período do evento.

**Parte evento (Fase 5) — defesa em profundidade:**
- DTO: `EventoForm.isDatasValidas()` com `@AssertTrue`.
- Service: `EventoService.validarDatas(form)` como guarda-corpo.
- Teste: `EventoServiceTest.criarComDataFimAntesDeDataInicio...`

**Parte atividade (Fase 6) — defesa em profundidade:**
- DTO: `AtividadeForm.isIntervaloValido()` com `@AssertTrue` — cobre
  só `fim > inicio`, porque o DTO não conhece o evento pai.
- Service: `AtividadeService.validarIntervalo(form, evento)` — valida
  `fim > inicio` **e** `inicio.toLocalDate() >= evento.dataInicio` **e**
  `fim.toLocalDate() <= evento.dataFim`.
- Por que `toLocalDate()`: o evento é `LocalDate` (sem hora); a
  atividade é `LocalDateTime`. Comparar por dia é o que o organizador
  pensa ("minha atividade está nos dias do evento"). Comparar com
  `atStartOfDay`/`atTime(23,59)` inventa um horário que o organizador
  nunca definiu no evento.
- Testes: `AtividadeServiceTest.criarComFimAntesDoInicio...` e
  `AtividadeServiceTest.criarComAtividadeForaDoPeriodo...`

**O que NÃO fazer:**
- Validar "dentro do evento" no DTO (o DTO não tem acesso ao Evento).
- Usar `atStartOfDay`/`atTime` para comparação (cria restrição
  invisível no form de evento).

---

### RN03 — Inscrição em evento PUBLICADO ✅

**Descrição:** só aceita inscrição em atividade de evento `PUBLICADO`.

**Onde implementada:** `InscricaoService.inscrever`, passo **c**. Após
resolver a `Atividade` e validar a consistência `eventoId ↔ atividade`,
o service checa `atividade.getEvento().getStatus() != StatusEvento.PUBLICADO`
e lança `BusinessException("Este evento não está aberto para inscrições")`.
O bloqueio acontece antes de qualquer checagem de duplicidade ou de
vagas — evita expor informação ("você já está inscrito", "vagas
esgotadas") em evento fechado.

**Como testar:**
- Unitário: `InscricaoServiceTest.inscreverEmEventoRascunhoLancaBusinessException`
- Unitário: `InscricaoServiceTest.inscreverEmEventoEncerradoLancaBusinessException`
- Manual: logar como participante, abrir `/eventos/{id}` de um evento
  `RASCUNHO` (não deve nem aparecer na home nem permitir acesso direto
  — o detalhe público devolve 404) e, para `ENCERRADO`, tentar o POST
  manual via ferramenta de requisição → flash de erro.

**O que NÃO fazer:**
- Confiar apenas na renderização condicional do template (o POST manual
  burla; a RN vive no service).
- Reaproveitar a checagem de status do `EventoService.buscarPublicoPorId`
  — aquela protege o `GET` de detalhe (404); o `POST` de inscrição
  precisa da própria checagem (o `POST` não chama `buscarPublicoPorId`).

---

### RN04 — Sem inscrição duplicada ✅

**Descrição:** participante não pode se inscrever duas vezes na mesma
atividade.

**Onde implementada (defesa em profundidade):**
- **Service:** `InscricaoService.inscrever`, passo **d** —
  `existsByUsuarioIdAndAtividadeId` antes de qualquer `save`. Mensagem:
  "Você já está inscrito nesta atividade".
- **Service (rede de segurança):** `save` envelopado em try/catch de
  `DataIntegrityViolationException` → relançado como `BusinessException`
  com a **mesma mensagem** da RN04. Cobre a corrida entre dois POSTs
  simultâneos do mesmo usuário.
- **Banco:** constraint `uk_inscricao_usuario_atividade` sobre
  `(usuario_id, atividade_id)`. O Postgres rejeita o segundo INSERT
  mesmo que o `existsBy` tenha passado em ambas as requisições.

**Como testar:**
- Unitário: `InscricaoServiceTest.inscreverDuplicadoLancaBusinessException`
- Manual: inscrever-se; recarregar `/eventos/{id}`; a UI já mostra
  "Cancelar inscrição" no lugar do botão "Inscrever-se"; forçar POST
  manual no mesmo endpoint → flash "Você já está inscrito nesta
  atividade".

**O que NÃO fazer:**
- Confiar só no `existsBy` — a janela entre `existsBy` e `save` é
  exatamente o que a constraint cobre.
- Confiar só na constraint — a mensagem crua de SQL é ilegível; a
  tradução para `BusinessException` é obrigatória.

---

### RN05 — Sem inscrição com vagas esgotadas ✅ (estendida na Fase 11)

**Descrição original (RN05):** sem inscrição em atividade com vagas esgotadas.

**Onde implementada (original):** `InscricaoService.inscrever`, passo **e** —
`countByAtividadeId(atividadeId) >= atividade.getVagas()` →
`BusinessException("Vagas esgotadas para esta atividade")`. A contagem
usa a **fonte da verdade** (tabela de inscrições), não a coleção
carregada em memória. O `vagasRestantes` exibido no template usa o
mesmo `countByAtividadeId`, garantindo consistência entre UI e service.

**Extensão Fase 11 (EX01):** quando `countByAtividadeId(atividadeId) >=
atividade.getVagas()`, o `inscrever` **não rejeita mais**; coloca o
usuário em `ListaEspera` e retorna `false` (a assinatura real do service
é `boolean inscrever(Long eventoId, Long atividadeId, Long usuarioId)` —
`true` = inscrição confirmada, `false` = entrou em lista de espera). Se
`listaEsperaRepository.existsByUsuarioIdAndAtividadeId(usuarioId, atividadeId)`
já for `true`, lança `BusinessException("Você já está na lista de
espera desta atividade")` — defesa análoga à RN04.

**Ordem das checagens em `inscrever`:** RN03 (evento PUBLICADO) → RN04
(`existsByUsuarioIdAndAtividadeId` — já inscrito) → **EX02
(`validarSobreposicaoHoraria`)** → RN05/lista de espera
(`countByAtividadeId >= vagas`). Se o usuário colide por horário com
outra atividade em que já está inscrito, ele **não** entra em lista —
EX02 precede vagas. Entrar em lista de uma atividade que o usuário não
poderá cursar seria ruído operacional.

**Nota sobre race (mantida da Fase 7):** sem lock explícito, duas
inscrições simultâneas podem passar pela checagem quando resta 1 vaga;
ambas salvam. A invariante "N inscrições ≤ vagas" não tem constraint de
banco (não é expressável via `unique`). Aceito nesta fase — a checagem
amigável cobre o caso comum e a UI reflete a contagem real no próximo
render.

**Como testar:**
- Unitário: `InscricaoServiceTest.inscreverComVagasEsgotadasEntraNaListaDeEspera`
- Manual: encher vagas via UI → clicar "Entrar na lista de espera" →
  flash confirmando entrada. Repetir o POST → flash "Você já está na
  lista de espera desta atividade".

**O que NÃO fazer:**
- Usar `atividade.getInscricoes().size()` — a coleção pode estar
  desatualizada (LAZY + contexto de transação) e não reflete o total
  real; o `count` no banco é barato e correto.
- Decrementar `vagas` na `Atividade` como contador — vagas é a
  capacidade, não a disponibilidade; a disponibilidade é derivada.
- Colocar o usuário em lista quando ele colide por horário — EX02
  precede vagas por decisão de projeto (colisão de horário é infração
  de regra dura, não um estado recuperável).

---

### RN06 — Cancelamento só antes do início ✅

**Descrição:** cancelamento só antes do início da atividade.

**Onde implementada:** `InscricaoService.cancelar`, passo **c** —
`!LocalDateTime.now().isBefore(inscricao.getAtividade().getInicio())` →
`BusinessException("Não é possível cancelar após o início da
atividade")`. O `podeCancelar` do `AtividadeDetalheDTO` reflete
exatamente a mesma condição (`now < atividade.inicio`), mas o botão
"Cancelar inscrição" só é renderizado quando `podeCancelar = true`;
ainda assim o `POST` revalida no service (defesa em profundidade).

**Como testar:**
- Unitário: `InscricaoServiceTest.cancelarAntesDoInicioSucesso`
- Unitário: `InscricaoServiceTest.cancelarAposInicioLancaBusinessException`
- Manual: inscrever-se numa atividade futura → "Cancelar inscrição"
  visível; forçar via POST manual depois do horário de início (ou criar
  atividade iniciando "agora" e aguardar 1 minuto) → flash "Não é
  possível cancelar após o início da atividade".

**O que NÃO fazer:**
- Validar só no template (`podeCancelar`) — POST manual burla o botão.
- Usar `atividade.fim` como referência — a regra é o **início**, não o
  término (participante ausente no início não deve poder cancelar
  retroativamente).

---

### RN07 — Certificado só para evento ENCERRADO com presença ✅

**Descrição:** certificado só existe para evento `ENCERRADO` e se o
participante tiver presença em ≥ 1 atividade.

**Onde implementada:** `CertificadoService.gerar(eventoId, usuarioId)`
executa três checagens em ordem, cada falha →
`ResponseStatusException(HttpStatus.NOT_FOUND)`:

1. **Evento existe** — `eventoRepository.findById(eventoId)`
   `orElseThrow` → 404.
2. **Evento está `ENCERRADO`** — `evento.getStatus() != StatusEvento.ENCERRADO`
   → 404 (RN07).
3. **Participante tem presença** —
   `inscricaoRepository.findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(usuarioId, eventoId)`
   vazia → 404 (RN07).

**NUNCA `BusinessException`.** RN07 violada não é erro de negócio
recuperável (com flash + redirect) — é **ausência** do recurso. O
certificado não existe naquele estado. `ResponseStatusException` sobe
ao protocolo como 404 real; o `CertificadoController` **não captura**.

**Por que 404 (não 403, não flash):** 403 é "você não tem permissão";
404 é "não existe". RN07 é sobre existência, não sobre dono — usuário
logado tentando `/certificados/{eventoPublicado}` deve receber 404, não
"acesso negado". O professor vai testar via `curl` antes do encerramento
e ver 404 correto.

**Modelo derivado, não persistido:** certificado NÃO é entidade — é
view calculada de `Inscricao(presente=true)` + `Evento(ENCERRADO)` +
`Atividade` (soma de carga horária das atividades com presença).
Persistir criaria divergência entre "inscrição atual" e "certificado
emitido": se o organizador desmarcasse presença depois, o certificado
persistido ficaria mentindo. O documento é **derivado sob demanda** —
bate com o estado atual do banco a cada requisição.

**Certificado é POR EVENTO (não por atividade):** RF14 e RN07 usam
singular "evento" e plural "atividades". Um documento por evento,
somando as cargas das atividades com presença. Nunca um por atividade
— o participante recebe um certificado único do evento, listando as
atividades nas quais esteve presente.

**Como testar manualmente:**
- `/certificados/{eventoPublicado}` → **404**
- `/certificados/{eventoEncerrado sem presença}` → **404**
- `/certificados/{eventoEncerrado com presença}` → **200** com carga
  horária correta, lista de atividades e data de emissão.
- `/certificados/{id}` como anônimo → **302** `/login` (filtro de URL
  `hasRole("PARTICIPANTE")` na Fase 8).

**Como testar unitário:** `CertificadoServiceTest` (5 métodos):
- `gerarCertificadoEmEventoInexistenteLancaResponseStatusNotFound`
- `gerarCertificadoEmEventoPublicadoLancaResponseStatusNotFound`
- `gerarCertificadoEmEventoRascunhoLancaResponseStatusNotFound`
- `gerarCertificadoSemPresencaEmNenhumaAtividadeLancaResponseStatusNotFound`
- `gerarCertificadoComPresencaRetornaDTOComCargaHorariaSomada`

**O que NÃO fazer:**
- Persistir o certificado em tabela própria — cria divergência com o
  estado real das inscrições/presenças.
- Emitir por atividade — viola a leitura de RF14 + RN07 (documento
  único por evento).
- Retornar 403 em vez de 404 — confunde "não tem permissão" com
  "não existe".
- Capturar `ResponseStatusException` no controller — se capturasse,
  viraria flash + redirect em vez de 404 no protocolo.

---

## Princípios

- Toda RN vive no service (RT01).
- RN violada → `BusinessException` com mensagem clara ao usuário.
- Controller só captura `BusinessException` e traduz (BindingResult ou flash attribute).
- Quando a mesma regra existe no banco (unique, foreign key), manter AMBAS — defesa em profundidade.
- Regras de formato (tamanho, obrigatoriedade, email válido) vão em Bean Validation no DTO; regras de negócio (contexto, estado) vão no service.

### Regras locais de administração (Fase 4) ✅

Regras que não estão na numeração RN01–RN07 do PDF, mas são necessárias para integridade do CRUD administrativo.

**RL01 — Nome único de categoria** ✅
- Onde: `CategoriaService.criar` e `CategoriaService.editar`
- Defesa em profundidade: `Categoria.nome` tem `@Column(unique = true)` no banco, mas o service verifica antes e produz mensagem amigável.
- Teste: `CategoriaServiceTest.criarComNomeDuplicadoLancaBusinessException`

**RL02 — Categoria com eventos não pode ser excluída** ✅
- Onde: `CategoriaService.excluir`
- Mecanismo: `eventoRepository.countByCategoriaId(id)` > 0 → lança `BusinessException` com a contagem na mensagem.
- Por que: sem cascade em `Categoria.eventos` (decisão da Fase 1), deletar sem checagem geraria `DataIntegrityViolationException` ilegível. Preferimos mensagem clara e bloqueio.
- Teste: `CategoriaServiceTest.excluirCategoriaComEventosLancaBusinessException`

**RL03 — Admin não pode ser organizador** ✅
- Onde: `UsuarioService.concederOrganizador`
- Mecanismo: se o usuário tem `ROLE_ADMIN`, lança `BusinessException`.
- Por que: matriz de acesso do PDF separa explicitamente as duas funções. Admin não cria/edita eventos.
- UI: botão "Tornar organizador" oculto para admins na tela `/admin/usuarios` (defesa em profundidade).
- Teste: `UsuarioServiceTest.concederOrganizadorEmUsuarioAdminLancaBusinessException`

**RL04 — Organizador com eventos não pode ser rebaixado** ✅
- Onde: `UsuarioService.removerOrganizador`
- Mecanismo: `eventoRepository.existsByOrganizadorId(id)` → lança `BusinessException`.
- Por que: evita eventos órfãos (sem organizador que os gerencie).
- Teste: `UsuarioServiceTest.removerOrganizadorComEventosLancaBusinessException`

**RL05 — Promoção é aditiva** ✅
- Onde: `UsuarioService.concederOrganizador`
- Mecanismo: adiciona `ROLE_ORGANIZADOR` ao Set de perfis, sem remover `ROLE_PARTICIPANTE`. Usuário híbrido vê "Minhas inscrições" e "Meus eventos".
- Por que: o PDF diz "conceder ou retirar o perfil de organizador" (aditivo). Rebaixamento é a operação inversa — só remove `ROLE_ORGANIZADOR`.

**RL06 — Evento publicado excluído vira CANCELADO (soft delete)** ✅
- Onde: `EventoService.excluir`
- Mecanismo:
  - `RASCUNHO` → **hard delete** (`delete(e)`) — nunca foi publicado, sem risco de órfãos.
  - `PUBLICADO` → **soft delete** (`status = CANCELADO`) — preserva atividades e inscrições existentes.
  - `ENCERRADO` → `BusinessException` ("Evento encerrado não pode ser excluído").
  - `CANCELADO` → idempotente (nada a fazer).
- Por que: hard delete de evento publicado apagaria em cascata as atividades (`Evento→Atividade` tem cascade + orphanRemoval na Fase 1) e, por consequência, as inscrições. É perda de dados. O soft delete mantém o histórico consultável.
- UI: `/organizador/eventos` oculta CANCELADOS por padrão; toggle `?incluirCancelados=true` para visualizar. Badge "Cancelado" (vermelho).
- Testes: `EventoServiceTest.excluirRascunhoFazHardDelete`, `EventoServiceTest.excluirPublicadoFazSoftDeleteParaCancelado`, `EventoServiceTest.excluirEncerradoLancaBusinessException`

### RL07 — Promoção respeita EX02 e não duplica inscrição ✅

**Onde:** `InscricaoService.promoverDaListaDeEspera`, chamado dentro de
`InscricaoService.cancelar` (dentro da mesma transação).

**Regra:** ao promover o primeiro da fila após um cancelamento, pular
candidatos que:
- **(a)** já têm inscrição na atividade — defesa em profundidade contra
  estado inconsistente (inscrição criada por outro caminho enquanto o
  usuário ainda estava na fila). Nesse caso: `listaEsperaRepository.delete(le)`
  (limpa a entrada obsoleta) + `continue`.
- **(b)** colidem por horário com outra atividade do usuário —
  `temSobreposicao(u, atividade).isPresent()` + `continue`. A colisão é
  verificada via EX02 (mesma comparação `<` estrita usada em
  `inscrever`). O candidato **permanece** na fila (não é descartado),
  pois a colisão pode ser temporária — se ele cancelar a outra
  atividade, volta a ser elegível.

Promover **só o primeiro candidato elegível**. Se nenhum for elegível,
a vaga fica vazia (não trava) — o próximo `cancelar` tentará o próximo
da fila.

**Pré-condições de promoção:**
- Evento **não** pode estar `ENCERRADO` nem `CANCELADO`.
- `count < vagas` (sempre verdadeiro por construção após o cancelamento).

**Por que não promove após início:** a regra não está escrita
explicitamente no PDF; a decisão é coerente com RN06 (cancelamento após
início é proibido; promoção após início criaria inscrição em atividade
já em andamento). **Decisão de projeto**, não RN do PDF.

**Teste:** `InscricaoServiceTest.cancelarPromovePrimeiroDaListaDeEspera`.

**Nota de concorrência:** a promoção é feita dentro do `@Transactional`
do `cancelar`. Em produção com alto volume, considerar lock pessimista
(`@Lock(PESSIMISTIC_WRITE)` em `findByAtividadeIdOrderByDataHoraAsc`);
para o escopo acadêmico, o `@Transactional` serializa o suficiente.

## Notas de arguição

- **Por que RN01 está em dois lugares (banco + service)?** Banco garante a invariante contra concorrência; service garante mensagem legível ao usuário antes de chegar ao SQL.
- **Por que `BusinessException` e não `IllegalArgumentException`?** Separa falhas previstas de negócio de erros de programação; o controller captura só `BusinessException` e sabe que pode exibir a mensagem ao usuário.
- **O que acontece se dois cadastros simultâneos com o mesmo email?** Ambos passam pelo `existsByEmail`, mas o `unique` do banco barra o segundo `save`; o `DataIntegrityViolationException` é relançado como `BusinessException` — usuário recebe a mesma mensagem amigável.
- **Por que normalizar para minúsculas é regra de negócio (não de formato)?** Formato é "tem arroba e ponto"; normalização define a identidade lógica do usuário (unicidade por email), que é semântica de negócio.
- **Por que bloquear em vez de cascade?** cascade em Categoria apagaria eventos em cascata, o que é catastrófico em produção (perda de dados); bloqueio força o admin a decidir.
- **Por que promoção aditiva?** o PDF separa as funções de admin e organizador, mas um usuário pode legitimamente ser participante E organizador ao mesmo tempo.
- **Por que RN02 está em dois lugares (DTO + service)?** DTO para UX, service para garantir regra independente de quem chama.
- **Por que `@AssertTrue` retorna `true` quando uma data é null?** evitar mensagem duplicada no campo vazio (mesmo padrão da Fase 3 com `isSenhasIguais`).
- **Por que o DTO valida só parte da RN02 (atividade)?** o `AtividadeForm` não conhece o `Evento` pai; a validação contextual (`inicio >= evento.dataInicio`) precisa do service.
- **Por que `toLocalDate()` em vez de comparar LocalDateTime?** semântica: o evento é um intervalo de dias, não de horários.

## Notas de arguição (Fase 7)

- **Por que RN04 está em duas camadas (service + constraint do banco) e o que acontece na corrida?** O `existsByUsuarioIdAndAtividadeId` cobre o caso comum com mensagem amigável, mas a janela entre `existsBy` e `save` permite que dois POSTs simultâneos do mesmo usuário vejam `false` e tentem salvar. A constraint `uk_inscricao_usuario_atividade` é quem garante a invariante: o segundo `save` dispara `DataIntegrityViolationException`, capturada no service e relançada como `BusinessException("Você já está inscrito nesta atividade")` — a mensagem final é idêntica à da RN04 "amigável", independentemente de qual das duas camadas bloqueou. Sem a constraint, a corrida virava duplicata em produção; sem o `existsBy`, o usuário veria erro genérico de banco.

- **Por que RN05 usa `countByAtividadeId` e não `atividade.getInscricoes().size()`?** Três motivos. (1) Correção: `atividade.getInscricoes()` é `LAZY` e, dependendo do ciclo de vida do contexto de persistência, pode estar desatualizada ou incompleta em relação ao banco — a fonte da verdade é a tabela de inscrições. (2) Eficiência: trazer N `Inscricao` só para contar desperdiça banda e memória; o `SELECT COUNT(*)` é O(1) no índice. (3) Consistência entre views: o `AtividadeDetalheDTO.vagasRestantes` também usa `countByAtividadeId`, então template e service calculam a mesma coisa com o mesmo número. O N+1 resultante (uma query por atividade na listagem do evento) é aceito nesta fase — o número de atividades por evento é pequeno e o cálculo é correto; otimização via `GROUP BY` fica para uma fase de performance.

- **Por que RN06 não é validada no template (POST manual burla)?** O template usa `podeCancelar` para esconder o botão "Cancelar inscrição" quando `now >= atividade.inicio`, mas isso é UX, não segurança. Qualquer usuário autenticado pode forjar um POST para `/inscricoes/{id}/cancelar` com `curl`, DevTools ou um form manual — o navegador não impede. Se a regra só existisse no Thymeleaf, um aluno atrasado conseguiria cancelar depois do início e recuperar a vaga (ou pior, distorcer presença). Por isso a mesma condição (`now < atividade.inicio`) é reavaliada no service: o template reflete, o service decide.

- **Por que `usuarioId` nunca vem do form (RS06)?** Se o `usuarioId` fosse `@RequestParam` ou hidden input, o participante poderia cancelar/inscrever em nome de outro trocando o valor no HTML — quebra total de isolamento. O controller resolve o usuário a partir do `Principal` (`principal.getUsuario().getId()`) e o passa ao service; o service, por sua vez, confirma o dono (`inscricao.getUsuario().getId() == usuarioId`) antes de qualquer operação sensível, lançando `AcessoNegadoException` (403) em caso de divergência. É a mesma defesa em profundidade da Fase 5 aplicada a cancelamento: identidade vem do token de sessão, nunca do corpo da requisição. O `organizadorId` de RF08 segue a mesma lógica — vem do `Principal`, não do form.

## Notas de arguição (Fase 8)

- **Por que 404 (e não 403) para RN07 violada?** RN07 é sobre **existência**, não sobre autorização. O certificado não existe enquanto o evento não está `ENCERRADO` e o participante não tem presença — não é o caso de "existe, mas você não pode ver". 403 sinaliza "recurso existe, permissão negada"; 404 sinaliza "recurso não existe". Se usássemos 403, o professor testando `/certificados/{eventoPublicado}` via `curl` veria "acesso negado", o que daria a entender que o certificado existe e só falta permissão — induz a erro de diagnóstico. Além disso, 404 não vaza existência de recurso alheio (embora aqui o `usuarioId` filtre antes, então nem haveria o que vazar). Por isso `ResponseStatusException(NOT_FOUND)` em todos os três pontos de falha — inexistência do evento, status errado, lista vazia de presenças.

- **Por que certificado é por evento e não por atividade?** A leitura da especificação é direta: RF14 fala em "certificado de participação no evento" (singular), e RN07 condiciona o certificado do