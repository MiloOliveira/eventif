# SEGURANCA.md — EventIF

Mapa RS01–RS07. Em conflito com o código, o código vence; em conflito com `docs/ESPECIFICACAO.md`, este vence.

Fase atual: 2. RS05 e RS06 têm implementação prevista para fases futuras — ver seção Pendências.

## Status geral

| ID | Descrição curta | Status | Fase |
|---|---|---|---|
| RS01 | `SecurityFilterChain` com login próprio | ✅ implementado | 2 |
| RS02 | `UserDetailsService` carrega do banco por email | ✅ implementado | 2 |
| RS03 | Senhas com `BCryptPasswordEncoder` | ✅ implementado | 2 |
| RS04 | Regras por URL (público / organizador / admin / autenticado) | ✅ implementado | 2 |
| RS05 | Organizador só altera os próprios eventos — 403 ao trocar `id` | ⏳ previsto | 5 |
| RS06 | Participante só vê/cancela as próprias inscrições | ⏳ previsto | 7 |
| RS07 | Menus por perfil com `sec:authorize` + admin criado na subida | ✅ implementado | 2 |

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
  - `.requestMatchers("/", "/eventos/**", "/cadastro", "/login", "/css/**", "/js/**", "/images/**", "/error").permitAll()`
  - `.requestMatchers("/organizador/**").hasRole("ORGANIZADOR")`
  - `.requestMatchers("/admin/**").hasRole("ADMIN")`
  - `.anyRequest().authenticated()`

**Como testar manualmente:**
1. `GET /` sem login → 200
2. `GET /admin/x` sem login → 302 `/login`
3. Login como `ROLE_PARTICIPANTE`, `GET /admin/x` → 403
4. Login como `ROLE_ADMIN`, `GET /admin/x` → 404 (autorização passou, rota não existe)
5. Login como `ROLE_ADMIN`, `GET /organizador/x` → 403 (admin **não** é organizador)

**O que a arguição vai cobrar:**
- Por que `hasRole("ADMIN")` casa com authority `ROLE_ADMIN` (prefixo automático).
- Por que admin recebe 403 em `/organizador/**` (matriz de acesso do PDF: admin não organiza eventos).
- Ordem dos `requestMatchers` — o primeiro que casa vence.

---

### RS05 — Organizador só altera os próprios eventos

**Requisito:** Organizador só altera os próprios eventos — trocar `id` na URL resulta em 403.

**Onde está implementado:**
Será implementado na Fase 5. Hoje, apenas a proteção de URL `/organizador/**` → `hasRole("ORGANIZADOR")` (RS04) existe. A checagem de dono (comparar `evento.organizador` com o usuário da sessão) virá no `EventoService`.

**Como testar manualmente:**
Teste disponível a partir da Fase 5.

**O que a arguição vai cobrar:**
- Por que a checagem de dono vive no `service` e não no controller.
- Por que trocar `id` na URL de recurso alheio deve dar 403 (não 404, não 500).

---

### RS06 — Participante só vê e cancela as próprias inscrições

**Requisito:** Participante só vê e cancela as próprias inscrições — usuário vem da sessão, não do form.

**Onde está implementado:**
Será implementado na Fase 7. Hoje, apenas a proteção de URL `/organizador/**` e `/admin/**` existe; as rotas `/minhas-inscricoes` e `/inscricoes/**` ainda não foram criadas.

**Como testar manualmente:**
Teste disponível a partir da Fase 7.

**O que a arguição vai cobrar:**
- Por que o `usuarioId` nunca vem de campo de formulário (vem de `Principal`/`@AuthenticationPrincipal`).
- Como o `InscricaoService` mapeia dono divergente para 403.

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

## Credenciais de teste

| Email | Senha | Perfil | Fase em que aparece |
|---|---|---|---|
| `admin@eventif.local` | `admin123` | `ROLE_ADMIN` | 2 |

Participante e organizador virão com o seed da Fase 10 (RT04).

## Pendências

| RS | O que falta | Fase | Observação |
|---|---|---|---|
| RS05 | Checagem de dono no `EventoService` + `@PreAuthorize` nas rotas `/organizador/**` | 5 | Depende de rotas `/organizador/**` e `@EnableMethodSecurity`. |
| RS06 | Checagem de dono no `InscricaoService` + `@AuthenticationPrincipal` nas rotas de participante | 7 | Depende das rotas `/minhas-inscricoes` e `/inscricoes/**`. |

## Links do menu já publicados (e 404s temporários)

| Link | Perfil | Rota | Existe a partir de |
|---|---|---|---|
| Minhas inscrições | `PARTICIPANTE` | `/minhas-inscricoes` | Fase 8 |
| Meus eventos | `ORGANIZADOR` | `/organizador/eventos` | Fase 5 |
| Admin | `ADMIN` | `/admin/categorias` | Fase 4 |

Nota: retornam 404 até a fase correspondente — comportamento aceitável durante o desenvolvimento; todas as rotas existirão na entrega final.

## Como validar o documento

- `docs/PROGRESSO.md` — seção "Fase 2 — Segurança", bloco "Validação executada" (comandos e resultados).
- `SegurancaSmokeTest` — 7 métodos que materializam RS04 (e, por consequência, RS01/RS02/RS03/RS07 no fluxo de login).
- `mvn test` verde antes do commit da Fase 2.