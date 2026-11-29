# REGRAS_NEGOCIO.md — EventIF

Mapa de RN01 a RN07. Toda regra de negócio vive na camada service (RT01). Em conflito com o código, o código vence.

RN01 implementada (Fase 3). RN02 completa (Fase 5 evento + Fase 6 atividade). RN03–RN07 pendentes. Regras locais implementadas até RL06 (Fase 5.5).

## Tabela mestre

| RN | Descrição curta | Status | Onde implementada | Coberta por teste |
|---|---|---|---|---|
| RN01 | Email do usuário é único | ✅ | `UsuarioService.cadastrar` + `Usuario.email` (`unique = true`) | `UsuarioServiceTest.cadastrarComEmailDuplicadoLancaBusinessException` · `UsuarioServiceTest.cadastrarComEmailEmCaixaAltaNormalizaParaMinusculas` |
| RN02 | Evento: `dataFim >= dataInicio`; atividade: `fim > inicio` e dentro do período do evento | ✅ | `EventoService.validarDatas` + `EventoForm.isDatasValidas` (evento); `AtividadeService.validarIntervalo` + `AtividadeForm.isIntervaloValido` (atividade) | `EventoServiceTest.criarComDataFimAntesDeDataInicio...` + `AtividadeServiceTest.criarComFimAntesDoInicio...` + `AtividadeServiceTest.criarComAtividadeForaDoPeriodo...` |
| RN03 | Só aceita inscrição em atividade de evento `PUBLICADO` | ⏳ (Fase 7) | `InscricaoService.inscrever` | — |
| RN04 | Participante não pode se inscrever duas vezes na mesma atividade | ⏳ (Fase 7) | `InscricaoService.inscrever` + `uk_inscricao_usuario_atividade` | — |
| RN05 | Sem inscrição em atividade com vagas esgotadas | ⏳ (Fase 7) | `InscricaoService.inscrever` | — |
| RN06 | Cancelamento só antes do início da atividade | ⏳ (Fase 7) | `InscricaoService.cancelar` | — |
| RN07 | Certificado só para evento `ENCERRADO` e com presença em ≥ 1 atividade | ⏳ (Fase 8) | `CertificadoService` / `InscricaoService` | — |
| RL01 | Nome único de categoria | ✅ | CategoriaService.criar/editar | CategoriaServiceTest.criarComNomeDuplicadoLancaBusinessException |
| RL02 | Categoria com eventos não exclui | ✅ | CategoriaService.excluir | CategoriaServiceTest.excluirCategoriaComEventosLancaBusinessException |
| RL03 | Admin não vira organizador | ✅ | UsuarioService.concederOrganizador | UsuarioServiceTest.concederOrganizadorEmUsuarioAdminLancaBusinessException |
| RL04 | Organizador com eventos não rebaixa | ✅ | UsuarioService.removerOrganizador | UsuarioServiceTest.removerOrganizadorComEventosLancaBusinessException |
| RL05 | Promoção é aditiva | ✅ | UsuarioService.concederOrganizador | (coberto indiretamente por UsuarioServiceTest) |
| RL06 | Evento publicado excluído vira CANCELADO | ✅ | EventoService.excluir | EventoServiceTest.excluirPublicadoFazSoftDeleteParaCancelado |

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

### RN03 — Inscrição em evento PUBLICADO (⏳ Fase 7)

**Descrição:** só aceita inscrição em atividade de evento `PUBLICADO`.

**Onde será implementada:** `InscricaoService.inscrever`.

**Como testar (previsto):** tentar inscrever-se em atividade de evento `RASCUNHO` ou `ENCERRADO` → mensagem clara.

---

### RN04 — Sem inscrição duplicada (⏳ Fase 7)

**Descrição:** participante não pode se inscrever duas vezes na mesma atividade.

**Onde será implementada:** `InscricaoService.inscrever`, apoiada pela constraint `uk_inscricao_usuario_atividade`.

**Como testar (previsto):** segunda inscrição na mesma atividade → mensagem clara; tentativa concorrente → `BusinessException` em vez de erro de banco cru.

---

### RN05 — Sem inscrição com vagas esgotadas (⏳ Fase 7)

**Descrição:** sem inscrição em atividade com vagas esgotadas.

**Onde será implementada:** `InscricaoService.inscrever`, contando via `InscricaoRepository.countByAtividadeId` contra `Atividade.vagas`.

**Como testar (previsto):** inscrever até encher as vagas; a próxima tentativa → mensagem clara.

---

### RN06 — Cancelamento só antes do início (⏳ Fase 7)

**Descrição:** cancelamento só antes do início da atividade.

**Onde será implementada:** `InscricaoService.cancelar`, comparando `Atividade.inicio` com `LocalDateTime.now()`.

**Como testar (previsto):** cancelar inscrição de atividade já iniciada → mensagem clara.

---

### RN07 — Certificado só para evento ENCERRADO com presença (⏳ Fase 8)

**Descrição:** certificado só existe para evento `ENCERRADO` e se o participante tiver presença em ≥ 1 atividade.

**Onde será implementada:** `CertificadoService` (ou consulta equivalente no `InscricaoService`), verificando `Evento.status == ENCERRADO` e `Inscricao.presente == true`.

**Como testar (previsto):** abrir `/certificado/{eventoId}` antes do encerramento → negado; evento encerrado sem presença → negado; com presença → página renderiza.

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