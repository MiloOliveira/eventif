# PROGRESSO.md — EventIF

Estado do projeto, fase a fase. **Atualizar ao final de cada fase concluída.**
Última atualização: ⟨preencher⟩

## Resumo

- **Fase atual:** 1 (planejamento — aguardando 3 confirmações)
- **Último commit:** ⟨rodar `git log --oneline -1`⟩
- **Prazo de entrega:** 03/12/2026
- **Tag de entrega:** ⟨a criar ao final⟩

## Checklist

Convenção: ✅ concluída · 🔄 em andamento · ⏳ pendente

### Obrigatórias (fases 0–10)

- [x] Fase 0 — Esqueleto executável
- [🔄] Fase 1 — Modelo de domínio + repositórios
- [ ] Fase 2 — Segurança (SecurityConfig + UserDetailsService + DataInitializer de perfis/admin)
- [ ] Fase 3 — Cadastro público + Login/Logout customizados
- [ ] Fase 4 — Admin: CRUD de Categoria + gestão de usuários
- [ ] Fase 5 — Eventos do organizador (CRUD, publicar, encerrar)
- [ ] Fase 6 — Atividades + registro de presença
- [ ] Fase 7 — Inscrições do participante + **testes EX04 (RN03/RN04/RN05)**
- [ ] Fase 8 — Minhas inscrições + Certificado
- [ ] Fase 9 — Refinamento de UI (`sec:authorize`, validação por campo, flash)
- [ ] Fase 10 — Seed de exemplo + README + Dockerfile + docker-compose

### Opcionais (fase 11)

- [ ] EX01 — Lista de espera com promoção automática
- [ ] EX02 — Bloqueio de inscrição em atividades com horário sobreposto
- [x] EX04 — Testes JUnit de 3 regras (adiantado para a Fase 7)

## Notas por fase

### Fase 0 — Esqueleto executável ✅

**Entregue:**
- POM corrigido: Spring Boot **3.5.16** (estava em 4.2.0), `spring-boot-starter-web` (era `webmvc`), starters de teste consolidados (`spring-boot-starter-test` + `spring-security-test` + `h2` test-only)
- `application.yml` + `application-dev.yml` (Postgres) + `application-test.yml` (H2)
- `fragments/layout.html` com fragments `head(title)`, `header`, `flash`, `footer`
- `HomeController` + `templates/home.html`
- `SecurityConfig` mínimo: `/`, `/css/**`, `/js/**`, `/images/**`, `/error` públicos; resto autenticado; `formLogin` e `logout` padrão; bean `BCryptPasswordEncoder`
- `.gitignore`

**Validação executada:**
- `mvn clean test-compile` → BUILD SUCCESS
- `mvn spring-boot:run` → sobe na 8080
- `GET /` → 200
- `GET /rota-inexistente` → 302 para `/login`
- Nenhuma entidade, controller extra ou `DataInitializer` criado

**Desvios do plano:** nenhum.

**Decisões reveladas durante a execução:**
- JDK Temurin 21.0.13.1, Maven 3.10.2, Windows 11
- Postgres em container Docker (`localhost:5432`, db `eventif`, user `postgres`)

---

### Fase 1 — Domínio + repositórios 🔄

**Status:** em planejamento (Modo 1). Prompt ainda não executado.

**Aguardando confirmação de 3 decisões antes do Prompt 1:**
1. `Atividade.cargaHoraria` como `Integer` (horas inteiras) — vs. `BigDecimal`
2. `Evento.dataInicio`/`dataFim` como `LocalDate` — vs. `LocalDateTime`
3. Nome de tabela singular (`usuario`, não `users`) em Postgres

**Escopo planejado:**
- 6 entidades: `Usuario`, `Perfil`, `Categoria`, `Evento`, `Atividade`, `Inscricao`
- 3 enums: `StatusEvento`, `TipoAtividade`, `RoleNome`
- 6 repositórios com `findByStatus(..., Pageable)` (RT02) e `findByStatusAndCategoriaId(..., Pageable)` (RF09)
- `uniqueConstraint` nomeada em `Inscricao` (`uk_inscricao_usuario_atividade`)

**Critério de aceite planejado:**
- `mvn clean test-compile` verde
- 7 tabelas criadas no Postgres: `usuario`, `perfil`, `usuario_perfil`, `categoria`, `evento`, `atividade`, `inscricao`
- `\d inscricao` mostra a constraint `uk_inscricao_usuario_atividade`
- `usuario.email` com índice único
- Teste `@DataJpaTest` de contexto verde
- Commit `Fase 1: modelo de domínio e repositórios`

**Decisões travadas já herdadas do AGENTS.md:** sem Lombok, `fetch=LAZY` em tudo, `cascade` só em `Evento→Atividade` e `Atividade→Inscricao`, `equals`/`hashCode` por `id`, sem `toString` em entidade, `@Enumerated(STRING)`.

---

### Fases 2–10 ⏳

Não iniciadas. O prompt de cada fase será arquivado em `docs/PROMPTS/prompt-NN.md` no momento da execução.

Estrutura prevista (ver `AGENTS.md` para o fluxo completo):
- Fase 2 — Segurança completa (RS01–RS07)
- Fase 3 — Cadastro + Login custom (RF01, RF02)
- Fase 4 — Admin (RF03, RF04)
- Fase 5 — Eventos (RF05, RF06, RN02)
- Fase 6 — Atividades + presença (RF07, RF08)
- Fase 7 — Inscrições + testes EX04 (RF09–RF12, RN03–RN06)
- Fase 8 — Minhas inscrições + certificado (RF13, RF14, RN07)
- Fase 9 — UI (`sec:authorize`, validação por campo, flash)
- Fase 10 — Seed + README + Docker (RT04, RT05)

### Fase 11 — Extras ⏳

Só depois que todas as fases obrigatórias estiverem verdes.
- EX01 — lista de espera com promoção no cancelamento
- EX02 — bloqueio de sobreposição de horários na inscrição
- (EX04 já adiantado na Fase 7)

## Próximos passos imediatos

1. Confirmar as 3 decisões da Fase 1 (acima)
2. Executar `docs/PROMPTS/prompt-01.md`
3. Validar os critérios de aceite da Fase 1
4. Criar `docs/DOMINIO.md` a partir das entidades geradas
5. Commit `Fase 1: modelo de domínio e repositórios`
6. Atualizar este arquivo (marcar Fase 1 como ✅, iniciar Fase 2)

## Ambiente local

- **JDK:** Temurin 21.0.13.1 — `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`
- **Maven:** 3.10.2 — `C:\Users\valde\apache-maven-3.10.2`
- **Postgres:** container Docker — `localhost:5432` · db `eventif` · user `postgres`
- **SO:** Windows 11
- **IDE:** ⟨preencher⟩

## Referência

- **Especificação destilada:** `docs/ESPECIFICACAO.md`
- **Contexto para chat novo:** `AGENTS.md` (raiz)
- **Prompts arquivados:** `docs/PROMPTS/prompt-NN.md`
- **PDF original:** ⟨se quiser versionar, em `docs/`⟩
- **Entrega:** tag final no Git + link no ambiente da disciplina — prazo **03/12/2026**

## Histórico de atualizações

| Data | O que mudou |
|---|---|
| ⟨25/nov/2026⟩ | Criação do arquivo; Fase 0 concluída; Fase 1 em planejamento |