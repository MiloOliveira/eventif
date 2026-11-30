<!-- docs/SEGURANCA.md -->
# SEGURANCA.md — EventIF

Mapa RS01–RS07. Em conflito com o código, o código vence; em conflito com `docs/ESPECIFICACAO.md`, este vence.

RS01–RS07 implementados. RS06 implementado (Fase 7) e estendido ao certificado (Fase 8). RS05 estendido a atividades (Fase 6) e a presenças (Fase 7).

## Status geral

| ID | Descrição curta | Status | Onde implementado | Como testar | Fase |
|---|---|---|---|---|---|
| RS01 | `SecurityFilterChain` com login próprio | ✅ | `SecurityConfig#securityFilterChain` + `LoginController#login` + `templates/login.html` | `GET /login` → 200; login válido → header; logout → 302 `/?logout` | 2 |
| RS02 | `UserDetailsService` carrega do banco por email | ✅ | `UsuarioDetailsService#loadUserByUsername` + `UsuarioRepository#findByEmail` (`@EntityGraph`) | Login com email cadastrado → autentica; inexistente → 302 `/login?error` | 2 |
| RS03 | Senhas com `BCryptPasswordEncoder` | ✅ | `SecurityConfig#passwordEncoder` + `DaoAuthenticationProvider` + `DataInitializer` | `SELECT senha FROM usuario` → prefixo `$2a$`/`$2b$` | 2 |
| RS04 | Regras por URL (público / organizador / admin / autenticado) | ✅ | `SecurityConfig#securityFilterChain` | `/` público; `/admin/**` só admin; `/organizador/**` só organizador; 403 ao trocar | 2 |
| RS05 | Organizador só altera os próprios eventos — 403 ao trocar `id` | ✅ | `EventoService.buscarDoOrganizador` + `AcessoNegadoException` + `templates/error/403.html` | organizador A acessa `/organizador/eventos/{id-de-B}/editar` → 403 (página amigável) | 5 |
| RS06 | Participante só vê/cancela as próprias inscrições | ✅ | `SecurityConfig` (POST `/eventos/*/atividades/*/inscricoes` e `/inscricoes/**` restritos a `PARTICIPANTE`) + `InscricaoService.cancelar(inscricaoId, usuarioId)` + `InscricaoController` (não captura `AcessoNegadoException`) + `CertificadoService.gerar` (filtra por `usuarioId` da sessão) | Participante A tenta cancelar inscrição de B → 403; anônimo POST inscrição → 302 `/login`; admin/organizador sem `ROLE_PARTICIPANTE` → 403; `GET /certificados/{eventoX}` sem presença de A → 404 | 7 (estendido na 8) |
| RS07 | Menus por perfil com `sec:authorize` + admin criado na subida | ✅ | `templates/fragments/layout.html` + `DataInitializer#run` | Header por perfil; `SELECT * FROM usuario` mostra admin; idempotente | 2 |

## Requisitos

### RS01 — `SecurityFilterChain` com página de login própria

**Requisito:** `SecurityFilterChain` com página de login própria.

**Onde está implementado:**
- `SecurityConfig#securityFilterChain` — `.formLogin(...)` com `.loginPage("/login")` e `.loginProcessingUrl("/login")`
- `LoginController#login` — `@GetMapping("/login")` retornando a view `login`
- `templates/login.html` — formulário com `th:action="@{/login}"` e campos `name="username"` / `name="password"` (padrão do Spring Security)
- `SecurityConfig#securityFilterChain` — `.logout(...)` com `.logoutUrl("/logout")` e `.logoutSuccessUrl("/?logout")`

**Como testar manualmente:**
1. `GET /qualquer-rota-protegida` sem login → 302 para `/login`
2. `GET /login` → 200 com o formulário próprio renderizado
3. Enviar credenciais inválidas via POST `/login` → 302 para `/login?error`
4. Autenticado, POST `/logout` → 302 para `/?logout`

**O que a arguição vai cobrar:**
- Por que o POST `/login` não tem controller: é o `loginProcessingUrl` do filtro do Spring Security que processa.
- Onde os nomes `username`/`password` são definidos como padrão (e por que não renomear para `email`/`senha`).

---

### RS02 — `UserDetailsService` carrega usuário do banco pelo email

**Requisito:** `UserDetailsService` carrega usuário do banco pelo email.

**Onde está implementado:**
- `UsuarioDetailsService#loadUserByUsername` — busca via `UsuarioRepository#findByEmail` e lança `UsernameNotFoundException` se não encontrar
- `UsuarioRepository#findByEmail` — anotado com `@EntityGraph(attributePaths = "perfis")` para carregar `perfis` na mesma query (evita `LazyInitializationException` ao montar authorities fora da transação)
- `UsuarioUserDetails#getAuthorities` — mapeia `usuario.getPerfis()` para `SimpleGrantedAuthority(p.getNome())`
- `UsuarioUserDetails#getUsername` retorna `usuario.getEmail()`

**Como testar manualmente:**
1. Login com email cadastrado → autentica
2. Login com email inexistente → 302 `/login?error`
3. Após login, header mostra o nome do usuário logado (via `#authentication.principal.usuario.nome`)

**O que a arguição vai cobrar:**
- Por que `UserDetailsService` custom em vez do `InMemoryUserDetailsManager` padrão.
- Como as authorities são derivadas de `Perfil.nome` (String) sem enum no banco.
- Por que `@EntityGraph` no `findByEmail` é necessário.

---

### RS03 — Senhas com `BCryptPasswordEncoder`

**Requisito:** Senhas com `BCryptPasswordEncoder`.

**Onde está implementado:**
- `SecurityConfig#passwordEncoder` — `@Bean` retornando `new BCryptPasswordEncoder()`
- `SecurityConfig#securityFilterChain` — `DaoAuthenticationProvider.setPasswordEncoder(passwordEncoder)`
- `DataInitializer#run` — `passwordEncoder.encode("admin123")` antes de persistir o admin

**Como testar manualmente:**
1. Consultar `SELECT senha FROM usuario WHERE email = 'admin@eventif.local'` no Postgres → valor começa com `$2a$` ou `$2b$`, nunca `admin123`
2. Login com `admin123` → autentica (hash bate)

**O que a arguição vai cobrar:**
- Por que BCrypt e não SHA-256 puro.
- Onde o `PasswordEncoder` é injetado e usado no fluxo de autenticação.
- Por que o seed nunca grava senha em texto puro.

---

### RS04 — Regras por URL

**Requisito:** `/`, `/eventos/**`, `/cadastro`, `/login` públicas; `/organizador/**` só `ORGANIZADOR`; `/admin/**` só `ADMIN`; resto autenticado.

**Onde está implementado:**
- `SecurityConfig#securityFilterChain` — `.authorizeHttpRequests(...)`:
  - `.requestMatchers(HttpMethod.POST, "/eventos/*/atividades/*/inscricoes").hasRole("PARTICIPANTE")` (Fase 7 — **antes** do `permitAll` de `/eventos/**`)
  - `.requestMatchers(HttpMethod.POST, "/inscricoes/**").hasRole("PARTICIPANTE")` (Fase 7)
  - `.requestMatchers("/", "/eventos/**", "/cadastro", "/login", "/css/**", "/js/**", "/images/**", "/error").permitAll()`
  - `.requestMatchers("/organizador/**").hasRole("ORGANIZADOR")`
  - `.requestMatchers("/admin/**").hasRole("ADMIN")`
  - `.requestMatchers("/minhas-inscricoes").hasRole("PARTICIPANTE")` (Fase 8)
  - `.requestMatchers("/certificados/**").hasRole("PARTICIPANTE")` (Fase 8)
  - `.anyRequest().authenticated()`

**Como testar manualmente:**
1. `GET /` sem login → 200
2. `GET /admin/x` sem login → 302 `/login`
3. Login como `ROLE_PARTICIPANTE`, `GET /admin/x` → 403
4. Login como `ROLE_ADMIN`, `GET /admin/x` → 404 (autorização passou, rota não existe)
5. Login como `ROLE_ADMIN`, `GET /organizador/x` → 403 (admin **não** é organizador)
6. Anônimo, `POST /eventos/{id}/atividades/{aid}/inscricoes` → 302 `/login`
7. `ROLE_PARTICIPANTE`, mesmo POST → chega ao controller

**O que a arguição vai cobrar:**
- Por que `hasRole("ADMIN")` casa com authority `ROLE_ADMIN` (prefixo automático).
- Por que admin recebe 403 em `/organizador/**` (matriz de acesso do PDF: admin não organiza eventos).
- Ordem dos `requestMatchers` — o primeiro que casa vence.

---

### RS05 — Dono do evento ✅

**Descrição:** organizador só altera os próprios eventos. Trocar o
`id` na URL de um recurso alheio resulta em **HTTP 403**.

**Onde implementado:**
- `EventoService.buscarDoOrganizador(Long id, Long organizadorId)`:
  busca por `findById`, compara `evento.getOrganizador().getId()` com
  `organizadorId`; se diferentes, lança `AcessoNegadoException`.
- `AcessoNegadoException extends RuntimeException` com
  `@ResponseStatus(HttpStatus.FORBIDDEN)` — Spring mapeia para 403
  automaticamente.
- `templates/error/403.html` — página amigável com mensagem
  "Você não tem permissão para acessar este recurso".
- `OrganizadorEventoController`: **não captura** `AcessoNegadoException`.
  Só captura `BusinessException`. Se capturasse, viraria 302 (flash +
  redirect), violando RS05.

**Como o usuário chega ao service:**
- `@AuthenticationPrincipal UsuarioUserDetails principal` no controller
- `principal.getUsuario().getId()` é o id da sessão
- **Nunca** vem do formulário (defesa contra mass assignment)

**Por que `findById` + comparação, e não `findByIdAndOrganizadorId`:**
- `findByIdAndOrganizadorId` retornaria vazio em dois casos
  (não existe / é de outro) e você não conseguiria distinguir
  "não encontrado" de "acesso negado" para a mensagem.
- Comparar após buscar permite mensagens distintas — e simplifica
  o teste unitário com Mockito (mocka `findById` só).

**Como testar:**
- Unitário: `EventoServiceTest.buscarDoOrganizadorComOrganizadorDiferenteLancaAcessoNegadoException`
- Manual: criar organizador B, criar evento como B, logar como A,
  acessar `/organizador/eventos/{id-de-B}/editar` → 403

**Cobertura por operação (todas começam com `buscarDoOrganizador`):**
- `paraForm` (GET edição)
- `editar` (POST edição)
- `publicar` (POST)
- `encerrar` (POST)

**Extensão para atividades (Fase 6):**
- `AtividadeService.buscarDoOrganizador(atividadeId, eventoId, organizadorId)`
  faz duas checagens em ordem:
  1. `atividade.getEvento().getId().equals(eventoId)` — se diferente,
     `BusinessException("Atividade não pertence a este evento")`.
     Não é 403: o organizador pode ser dono dos dois eventos, mas a
     URL está inconsistente.
  2. `atividade.getEvento().getOrganizador().getId().equals(organizadorId)`
     — se diferente, `AcessoNegadoException` (403).
- Cobertura por operação: `paraForm`, `editar`, `excluir` (todas
  começam com `buscarDoOrganizador`).
- `criar` usa `buscarEventoParaForm` (checagem de dono do evento).
- Controller `OrganizadorAtividadeController` não captura
  `AcessoNegadoException`.

**Extensão para presenças (Fase 7 — RF08):**
- `OrganizadorPresencaController` (GET `/organizador/eventos/{eventoId}/atividades/{atividadeId}/inscritos`)
  chama `EventoService.buscarDoOrganizador` **e**
  `AtividadeService.buscarDoOrganizador` antes de listar as inscrições
  — a checagem de dono do evento **e** da atividade é feita no controller
  antes de qualquer leitura de inscrição alheia.
- `InscricaoService.atualizarPresencas(eventoId, atividadeId, organizadorId, presentesIds)`
  **revalida** o dono internamente antes de qualquer `save`:
  1. `atividade.getEvento().getId().equals(eventoId)` → senão
     `BusinessException("Atividade não pertence a este evento")`.
  2. `atividade.getEvento().getOrganizador().getId().equals(organizadorId)`
     → senão `AcessoNegadoException` (403).
- **Por que revalidar no service:** o `POST /presencas` pode ser forjado
  diretamente (curl/DevTools), sem passar pelo `GET` que faria a
  checagem do controller. Se a única checagem fosse no GET, um
  organizador mal-intencionado poderia marcar presença de inscritos de
  evento alheio enviando POST manual. A checagem no service é a
  **proteção real**; a do controller é UX (evita renderizar a página
  quando não tem permissão).
- Controller `OrganizadorPresencaController` **não captura**
  `AcessoNegadoException` (só `BusinessException`), preservando o 403.

**Por que a ordem das checagens importa:**
- Se o organizador passa `eventoId` do evento A e `atividadeId` de
  atividade do evento B (ambos eventos DELE), a URL está inconsistente
  → `BusinessException` (302 com flash). Não é problema de segurança.
- Se a atividade é de evento de OUTRO organizador → `AcessoNegadoException`
  (403).

**O que NÃO fazer:**
- `@PreAuthorize` no controller (SpEL complexo, dificulta arguição).
- Confiar em esconder o botão "Editar" na UI — é defesa em camada
  de apresentação, não de servidor.

---

### RS06 — Participante só vê e cancela as próprias inscrições ✅

**Descrição:** participante só vê e cancela as **próprias**
inscrições; o `usuarioId` sempre vem da sessão (`Principal`), nunca
do form. Trocar o `id` de inscrição alheia na URL resulta em
**HTTP 403**.

**Onde implementado:**

- **`SecurityConfig` — restrição de método por rota:**
  - `.requestMatchers(HttpMethod.POST, "/eventos/*/atividades/*/inscricoes").hasRole("PARTICIPANTE")` — declarado **antes** de `/eventos/**` `permitAll` (ordem importa: o primeiro matcher que casa vence; inverter resultaria em inscrição pública, violação direta de RS06).
  - `.requestMatchers(HttpMethod.POST, "/inscricoes/**").hasRole("PARTICIPANTE")` — cobre o `POST /inscricoes/{id}/cancelar`.
  - Efeito colateral desejado: admin e organizador puro (sem `ROLE_PARTICIPANTE`) recebem **403** ao tentar qualquer POST de inscrição/cancelamento; anônimo recebe **302 para `/login`** (fluxo de autenticação antes da autorização).

- **`InscricaoService.cancelar(inscricaoId, usuarioId)`:**
  - `inscricaoRepository.findById(inscricaoId)` → `ResponseStatusException(NOT_FOUND)` se não existe.
  - Compara `inscricao.getUsuario().getId()` com o `usuarioId` recebido; se diferentes, lança `AcessoNegadoException("Você não tem permissão para cancelar esta inscrição")` (`@ResponseStatus(FORBIDDEN)`).
  - Só depois das duas checagens aplica RN06 (bloqueio pós-início).

- **`InscricaoController`:**
  - Resolve o `usuarioId` a partir de `@AuthenticationPrincipal UsuarioUserDetails principal.getUsuario().getId()` — **nunca** lê `usuarioId` de `@RequestParam`, `@ModelAttribute` ou hidden input.
  - **Não captura** `AcessoNegadoException` (só `BusinessException`). Se capturasse, viraria 302 (flash + redirect), violando RS06.

- **`InscricaoService.inscrever(eventoId, atividadeId, usuarioId)`:**
  - Recebe `usuarioId` do controller (sessão). Cria `Usuario` por referência (`new Usuario(); setId(usuarioId)`) para o `save` sem SELECT extra — o vínculo FK é a identidade da sessão, não um valor de form.

- **Extensão Fase 8:** `CertificadoService.gerar` filtra por `usuarioId` da sessão na query `findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue` — usuário sem presença no evento cai em 404 independentemente de quem tenta; não há como vazar certificado alheio.

**Como testar manualmente:**
1. Logado como participante A, descobrir o `id` de uma inscrição do participante B; `POST /inscricoes/{id-de-B}/cancelar` → **403** (página amigável `error/403.html`).
2. Anônimo, `POST /eventos/{id}/atividades/{aid}/inscricoes` → **302** para `/login` (autenticação).
3. Logado como `ROLE_ADMIN` (sem `ROLE_PARTICIPANTE`), `POST /eventos/{id}/atividades/{aid}/inscricoes` → **403** (`hasRole("PARTICIPANTE")` barra admin).
4. Logado como organizador **sem** `ROLE_PARTICIPANTE`, `POST /inscricoes/{id}/cancelar` → **403**.
5. `POST` sem token CSRF (remover o `_csrf` do form via DevTools) → **403**.
6. Caminho feliz: participante A cancela **própria** inscrição antes do início → 302 com flash `mensagemSucesso = "Inscrição cancelada"`.
7. `GET /certificados/{eventoX}` logado como participante A → **404** se A não tem presença em X (mesmo que B tenha).

**Nota de ordem dos `requestMatchers`:** o `POST` de inscrição **precisa** vir antes do `permitAll` de `/eventos/**`. O `RequestMatcher` do Spring Security avalia em ordem e o primeiro que casa define a regra aplicada. Se a linha `hasRole("PARTICIPANTE")` ficasse depois de `/eventos/** permitAll`, o `permitAll` casaria primeiro e o `POST` de inscrição seria público — qualquer um (mesmo anônimo, mesmo admin) poderia inscrever em nome de qualquer `usuarioId` (ainda que o controller só resolva o `usuarioId` da sessão, o anônimo não teria sessão). A ordem é a parte silenciosa da RS06.

**Mapa de rotas da Fase 8:**
- `GET /minhas-inscricoes` → `hasRole("PARTICIPANTE")` — usuário sempre da sessão (`@AuthenticationPrincipal`); controller não aceita `usuarioId` de form/URL.
- `GET /certificados/{eventoId}` → `hasRole("PARTICIPANTE")` — `usuarioId` da sessão, `eventoId` apenas identifica o evento (não o dono); o service usa `findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(usuarioId, eventoId)`, de modo que o filtro de posse está na query.
- Nenhuma dessas rotas aceita `usuarioId` de form/URL — defesa contra mass assignment. Se um usuário mal-intencionado trocar o `eventoId` na URL, ele só consegue ver certificado de evento em que **ele mesmo** tem presença; caso contrário, 404 (RN07).

**O que a arguição vai cobrar:**
- Por que o `usuarioId` nunca vem de campo de formulário (vem de `Principal`/`@AuthenticationPrincipal`).
- Como o `InscricaoService` mapeia dono divergente para 403 (via `AcessoNegadoException` + `@ResponseStatus`).
- Por que o controller **não** captura `AcessoNegadoException` (se capturasse, 403 viraria 302 e a RS06 seria burlável por um usuário mal-intencionado que interpreta flash de erro como fluxo normal — o navegador não vê 403 e o log de auditoria não registra).
- Por que o filtro de URL (`hasRole("PARTICIPANTE")`) é defesa em camada de **autorização**, enquanto a comparação de dono no service é defesa em camada de **negócio** — as duas são necessárias: a primeira impede admin/organizador puro; a segunda impede participante A cancelar inscrição de B.
- Por que o certificado (Fase 8) herda RS06 sem checagem explícita de dono: o `usuarioId` da query é sempre o da sessão, então não há "dono divergente" possível — o pior caso é 404 (sem presença), nunca vazamento.

**O que NÃO fazer:**
- Receber `usuarioId` como `@RequestParam` ou hidden input — quebra total do isolamento.
- Filtrar inscrições no controller (`findById` + `if (dono)` no controller) — viola RT01 (regra no service).
- Retornar 404 em vez de 403 quando o dono é divergente — esconde o fato de que o recurso existe, mas é de outro; a RS05/RS06 usam 403 explicitamente para deixar o vínculo de posse visível na arguição.
- No certificado, inverter a ordem (buscar `Evento`, checar dono por organizador etc.) — RS06 aqui é resolvida pelo filtro de `usuarioId` na query, não por comparação explícita de dono. O 404 é a resposta correta para "não tem presença" (RN07), e não deve ser confundido com "acesso negado".

---

### RS07 — Menus por perfil + admin criado na subida

**Requisito:** Menus por perfil com `sec:authorize`; usuário `ADMIN` criado na subida da aplicação.

**Onde está implementado:**
- `templates/fragments/layout.html` — fragment `header` com `sec:authorize="isAnonymous()"`, `hasRole('PARTICIPANTE')`, `hasRole('ORGANIZADOR')`, `hasRole('ADMIN')`, `isAuthenticated()`
- Namespace `xmlns:sec="http://www.thymeleaf.org/extras/spring-security"` declarado no `<html>`
- `DataInitializer#run` — `@Profile("!test")` garante que só roda em dev/prod; cria os 3 perfis (`RoleNome.values()`) e o admin `admin@eventif.local` de forma idempotente
- `DataInitializer#run` — `@Transactional` para garantir atomicidade entre perfis e admin

**Como testar manualmente:**
1. Subir a app com Postgres vazio → `SELECT * FROM usuario` mostra `admin@eventif.local`; `SELECT * FROM perfil` mostra os 3 roles
2. Subir de novo → nenhuma duplicação (idempotência)
3. Login como admin → header exibe "Admin" e o nome "Administrador"; não exibe "Minhas inscrições" nem "Meus eventos"
4. Sem login → header exibe só "Entrar"

**O que a arguição vai cobrar:**
- Por que `sec:authorize` esconder botão não é segurança (RS04 é a proteção real).
- Por que `@Profile("!test")` no `DataInitializer` (testes usam H2 limpo).
- Por que `@Transactional` no `run`.

## Testes automatizados

- `SegurancaSmokeTest` — 7 métodos cobrindo RS04 e o encadeamento RS01/RS02 (`@SpringBootTest` + `@AutoConfigureMockMvc` + `@ActiveProfiles("test")`). Verifica: home pública; `/admin/**` e `/organizador/**` redirecionam sem autenticação; `ROLE_ADMIN` passa em `/admin/**` mas recebe 403 em `/organizador/**`; `ROLE_PARTICIPANTE` recebe 403 em `/admin/**`.
- `DominioSmokeTest` (Fase 1) — garante que o contexto JPA sobe com `@ActiveProfiles("test")`; indiretamente confirma que o `@Profile("!test")` do `DataInitializer` está funcionando (senão o seed criaria linhas e os `count()` não seriam zero).
- `EventoServiceTest` (Fase 5) — 4 métodos cobrindo RN02 e RS05.
- `AtividadeServiceTest` (Fase 6) — 4 métodos cobrindo RN02 (fim>inicio, dentro do período) e RS05 estendido a atividades.
- `InscricaoServiceTest` (Fase 7) — 9 métodos cobrindo RN03–RN06 e RS06 (`cancelarInscricaoDeOutroUsuarioLancaAcessoNegadoException`) e RF08 (presenças bidirecionais).
- `CertificadoServiceTest` (Fase 8) — 5 métodos cobrindo RN07 via `CertificadoService` (evento inexistente, evento não encerrado, rascunho, sem presença, caminho feliz). Indiretamente confirma a extensão RS06 do certificado: só gera quando o `usuarioId` da sessão tem presença (`findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue`).

## Cobertura de testes

| Teste | RS coberto | O que valida |
|---|---|---|
| `SegurancaSmokeTest` (7 métodos) | RS01, RS02, RS04, RS07 | Login, redirects, matriz de autorização |
| `EventoServiceTest.buscarDoOrganizadorComOrganizadorDiferenteLancaAcessoNegadoException` | RS05 | Trocar id na URL resulta em AcessoNegadoException (mapeada para 403) |
| `AtividadeServiceTest.buscarDoOrganizadorComOrganizadorDiferenteLancaAcessoNegadoException` | RS05 (estendido a atividades) | Trocar id de atividade/evento de outro organizador → 403 |
| `InscricaoServiceTest.cancelarInscricaoDeOutroUsuarioLancaAcessoNegadoException` | RS06 | Participante A tentar cancelar inscrição de B → AcessoNegadoException (mapeada para 403) |
| `CertificadoServiceTest.gerarCertificadoSemPresencaEmNenhumaAtividadeLancaResponseStatusNotFound` | RS06 (extensão Fase 8) | Usuário sem presença → 404; não há como vazar certificado alheio porque o `usuarioId` da query é sempre o da sessão |

## Credenciais de teste

| Email | Senha | Perfil | Fase em que aparece |
|---|---|---|---|
| `admin@eventif.local` | `admin123` | `ROLE_ADMIN` | 2 |
| `organizador@eventif.local` | `organizador123` | `ROLE_ORGANIZADOR` + `ROLE_PARTICIPANTE` | 7 (seed parcial) |
| `participante@eventif.local` | `participante123` | `ROLE_PARTICIPANTE` | 7 (seed parcial) |

## Pendências

Nenhuma pendência de segurança nesta fase. RS01–RS07 implementados. RS05 estendido a atividades (Fase 6) e presenças (Fase 7); RS06 concluído na Fase 7 e estendido ao certificado na Fase 8.

## Links do menu já publicados (e 404s temporários)

| Link | Perfil | Rota | Existe a partir de |
|---|---|---|---|
| Minhas inscrições | `PARTICIPANTE` | `/minhas-inscricoes` | Fase 8 |
| Meus eventos | `ORGANIZADOR` | `/organizador/eventos` | Fase 5 |
| Admin | `ADMIN` | `/admin/categorias` | Fase 4 |

Nota: retornam 404 até a fase correspondente — comportamento aceitável durante o desenvolvimento; todas as rotas existirão na entrega final.

## Notas de arguição

- **Por que `AcessoNegadoException` custom em vez de `AccessDeniedException` do Spring?** — previsibilidade (403 direto, sem redirect) e desacoplamento do service do framework.
- **Como o `@ResponseStatus` funciona?** — o Spring intercepta a exceção que sobe do controller e mapeia para o código HTTP; o `templates/error/403.html` é renderizado automaticamente.
- **Por que RS05 vai até atividades e não fica só no evento?** — a atividade herda o dono do evento; validar no service é mais confiável do que confiar que a URL sempre carrega o evento certo.
- **Por que RS05 estende a presenças (Fase 7) e revalida dono no `InscricaoService.atualizarPresencas` mesmo que o controller já tenha chamado `buscarDoOrganizador`?** — defesa em profundidade contra POST manual forjado sem GET. A checagem no controller é UX (evita renderizar a tela de inscritos quando não tem permissão); a checagem no service é a proteção real (impede que um organizador mal-intencionado marque presença em inscritos de evento alheio via `curl`).
- **Por que RS06 não confia em `AcessoNegadoException` capturado?** — porque se o controller capturasse e convertesse em flash+302 (padrão de `BusinessException`), o cliente veria um redirect em vez de 403, e o isolamento de dono deixaria de ser detectável por auditoria/monitoramento. `AcessoNegadoException` **precisa** chegar ao protocolo como 403.
- **Por que a extensão RS06 no certificado (Fase 8) usa 404 e não 403 quando o usuário não tem presença?** — RS06 aqui não é sobre "dono divergente" (não há `usuarioId` de form para divergir), é sobre **existência** do certificado para aquele usuário naquele evento. O filtro de posse já está na query (`findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(usuarioIdDaSessao, eventoId)`); se o retorno é vazio, o certificado simplesmente não existe — 404 é o código semanticamente correto (RN07), não 403. A garantia de isolamento é estrutural (query parametrizada pelo `usuarioId` da sessão), não uma comparação pós-fetch.

## Como validar o documento

- `docs/PROGRESSO.md` — seções "Fase 2 — Segurança", "Fase 5 — Eventos do organizador", "Fase 6 — Atividades do organizador", "Fase 7 — Inscrições + presença" e "Fase 8 — Minhas inscrições + certificado", bloco "Validação executada" (comandos e resultados).
- `SegurancaSmokeTest` — 7 métodos que materializam RS04 (e, por consequência, RS01/RS02/RS03/RS07 no fluxo de login).
- `EventoServiceTest` — método `buscarDoOrganizadorComOrganizadorDiferenteLancaAcessoNegadoException` materializa RS05.
- `AtividadeServiceTest` — método `buscarDoOrganizadorComOrganizadorDiferenteLancaAcessoNegadoException` materializa RS05 estendido a atividades.
- `InscricaoServiceTest` — método `cancelarInscricaoDeOutroUsuarioLancaAcessoNegadoException` materializa RS06 (dono divergente → 403).
- `CertificadoServiceTest` — método `gerarCertificadoSemPresencaEmNenhumaAtividadeLancaResponseStatusNotFound` materializa a extensão RS06 + RN07 do certificado (sem presença → 404, sem vazamento).
- `mvn test` verde antes de cada commit de fase.