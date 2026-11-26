# ESPECIFICACAO.md — EventIF

Especificação funcional e técnica do sistema **EventIF** (Sistema de Gestão de Eventos Acadêmicos).
Documento destilado do PDF do professor. Numeração (RF/RN/RS/RI/RT/EX) preservada.
**Este documento é a fonte de verdade dos requisitos. Em conflito com qualquer outro arquivo do projeto, este vence.**

## 1. Visão geral

Sistema web para divulgar eventos acadêmicos (semanas de curso, congressos, jornadas), receber inscrições em atividades, controlar presença e emitir certificados. Três públicos: **participante**, **organizador**, **administrador** — e um visitante anônimo.

## 2. Tecnologias obrigatórias

- Java 21 · Spring Boot 3.x
- Spring MVC + Thymeleaf (**SSR puro**; sem SPA/React)
- Spring Data JPA + Hibernate
- Spring Security 6 (form login + autorização por perfil)
- Banco relacional: **PostgreSQL** ou MySQL · **H2 só em testes**
- Maven ou Gradle · repositório Git

## 3. Perfis e matriz de acesso

| Perfil | Role | Função |
|---|---|---|
| Visitante | (sem login) | Vê eventos publicados, cria conta |
| Participante | `ROLE_PARTICIPANTE` | Inscreve-se em atividades, cancela, vê certificados |
| Organizador | `ROLE_ORGANIZADOR` | Cria e gerencia **os próprios** eventos/atividades, registra presença |
| Administrador | `ROLE_ADMIN` | Gerencia categorias, define quem é organizador |

### Matriz de acesso

| Funcionalidade | Visitante | Participante | Organizador | Admin |
|---|---|---|---|---|
| Ver eventos publicados | ✅ | ✅ | ✅ | ✅ |
| Inscrever-se / ver "Minhas inscrições" | ❌ | ✅ | ❌ | ❌ |
| Criar/editar eventos e atividades | ❌ | ❌ | **só os seus** | ❌ |
| Listar inscritos / registrar presença | ❌ | ❌ | **só os seus** | ❌ |
| Gerenciar categorias e usuários | ❌ | ❌ | ❌ | ✅ |

> **Atenção:** Admin **não** cria/edita eventos. Organizador **não** administra categorias nem usuários.

## 4. Modelo de domínio

Seis entidades JPA. Atributos mínimos obrigatórios — podem ser acrescentados.

| Entidade | Atributos mínimos | Relacionamentos |
|---|---|---|
| **Usuario** | id, nome, email (único), senha (BCrypt), ativo | `@ManyToMany` com `Perfil` |
| **Perfil** | id, nome (`ROLE_*`) | `@ManyToMany` com `Usuario` |
| **Categoria** | id, nome | `@OneToMany` com `Evento` |
| **Evento** | id, titulo, descricao, local, dataInicio, dataFim, status | `@ManyToOne` Categoria; `@ManyToOne` Usuario (organizador); `@OneToMany` Atividade |
| **Atividade** | id, titulo, tipo, ministrante, inicio, fim (`LocalDateTime`), cargaHoraria (h), vagas | `@ManyToOne` Evento; `@OneToMany` Inscricao |
| **Inscricao** | id, dataHora, presente (boolean) | `@ManyToOne` Usuario; `@ManyToOne` Atividade; **unique (usuario_id, atividade_id)** |

### Enums (obrigatoriamente `@Enumerated(EnumType.STRING)`)

- **StatusEvento:** `RASCUNHO`, `PUBLICADO`, `ENCERRADO`
- **TipoAtividade:** `PALESTRA`, `MINICURSO`, `OFICINA`

### Observações

- **Certificado não é entidade** — é uma página renderizada a partir das inscrições com presença.
- Datas em `java.time`.

## 5. Requisitos funcionais (14, todos obrigatórios)

### Acesso e administração

| ID | Descrição | Perfil |
|---|---|---|
| **RF01** | Cadastro público de conta (nome, email, senha). Conta nova recebe `ROLE_PARTICIPANTE`. | Público |
| **RF02** | Login e logout por formulário próprio. | Público |
| **RF03** | CRUD de Categoria. | Admin |
| **RF04** | Listar usuários e conceder/retirar perfil de organizador. | Admin |

### Eventos e atividades

| ID | Descrição | Perfil |
|---|---|---|
| **RF05** | CRUD de eventos próprios (evento nasce em `RASCUNHO`). | Organizador |
| **RF06** | Publicar e encerrar evento. | Organizador |
| **RF07** | CRUD de atividades dentro de um evento. | Organizador |
| **RF08** | Listar inscritos de uma atividade e marcar presença (checkboxes). | Organizador |

### Inscrições e certificados

| ID | Descrição | Perfil |
|---|---|---|
| **RF09** | Home pública com eventos `PUBLICADO`, paginada, com filtro por categoria. | Público |
| **RF10** | Detalhes do evento com atividades e vagas restantes. | Público |
| **RF11** | Inscrever-se em uma atividade. | Participante |
| **RF12** | Cancelar a própria inscrição. | Participante |
| **RF13** | Página "Minhas inscrições" com presença por atividade. | Participante |
| **RF14** | Certificado: evento `ENCERRADO`, página imprimível com nome, evento e carga horária das atividades com presença. | Participante |

## 6. Regras de negócio (7, todas no service)

Cada violação deve exibir mensagem clara ao usuário.

| ID | Regra |
|---|---|
| **RN01** | Email do usuário é único. |
| **RN02** | Evento: `dataFim ≥ dataInicio`. Atividade: `fim > inicio`, dentro do período do evento. |
| **RN03** | Só aceita inscrição em atividade de evento `PUBLICADO`. |
| **RN04** | Participante não pode se inscrever duas vezes na mesma atividade. |
| **RN05** | Sem inscrição em atividade com vagas esgotadas. |
| **RN06** | Cancelamento só antes do início da atividade. |
| **RN07** | Certificado só existe para evento `ENCERRADO` e se o participante tiver presença em ≥ 1 atividade. |

> **Onde vivem:** camada de serviço. Bean Validation nos DTOs valida formato; regras de negócio ficam no service (RT01).

## 7. Requisitos de segurança (7)

Proteção no servidor — esconder botão na tela **não conta**.

| ID | Descrição |
|---|---|
| **RS01** | `SecurityFilterChain` com página de login própria. |
| **RS02** | `UserDetailsService` carrega usuário do banco pelo email. |
| **RS03** | Senhas com `BCryptPasswordEncoder`. |
| **RS04** | Regras por URL: `/`, `/eventos/**`, `/cadastro`, `/login` públicas; `/organizador/**` só `ORGANIZADOR`; `/admin/**` só `ADMIN`; resto autenticado. |
| **RS05** | Organizador só altera os próprios eventos — trocar `id` na URL resulta em **403**. |
| **RS06** | Participante só vê e cancela as próprias inscrições — usuário vem da sessão, não do form. |
| **RS07** | Menus por perfil com `sec:authorize`; usuário `ADMIN` criado na subida da aplicação. |

## 8. Interface (Thymeleaf)

- **RI01** — Layout único com fragments (cabeçalho, menu, rodapé).
- **RI02** — Formulários com `th:object`/`th:field` e mensagens de validação por campo.
- **RI03** — Mensagem de sucesso/erro após cada ação (flash attributes).

### Telas mínimas (10)

| # | Tela | Perfil |
|---|---|---|
| 1 | Home com eventos publicados (paginada + filtro categoria) | Público |
| 2 | Detalhes do evento + atividades + vagas restantes | Público |
| 3 | Login e cadastro de conta | Público |
| 4 | Minhas inscrições | Participante |
| 5 | Certificado para impressão | Participante |
| 6 | Meus eventos | Organizador |
| 7 | Formulário de evento | Organizador |
| 8 | Atividades do evento + formulário de atividade | Organizador |
| 9 | Inscritos e presença | Organizador |
| 10 | Categorias e usuários | Admin |

## 9. Requisitos técnicos

| ID | Descrição |
|---|---|
| **RT01** | Camadas separadas: `controller → service → repository`. **Sem regra de negócio no controller.** |
| **RT02** | Spring Data JPA com ≥ 1 consulta derivada (ex.: `findByStatus`) **e** 1 consulta paginada. |
| **RT03** | Bean Validation (`@NotBlank`, `@Email`, `@Positive`). |
| **RT04** | Seed na subida: 2 categorias, 2 eventos com atividades, 1 usuário por perfil. |
| **RT05** | `README.md` com instruções completas de execução. |

## 10. Funcionalidades extras (opcionais)

Cada extra vale até 0,5 — teto total 1,0. Só conta se o obrigatório estiver funcionando.

| ID | Descrição |
|---|---|
| **EX01** | Lista de espera quando vagas acabam, com promoção automática no cancelamento. |
| **EX02** | Impedir inscrição em atividades com horários sobrepostos. |
| **EX03** | Certificado em PDF. |
| **EX04** | Testes JUnit de ≥ 3 regras de negócio. |

## 11. Contrato de aceite

Um projeto é considerado **funcional** quando:

1. Todos os **14 RFs** estão implementados e navegáveis.
2. Todas as **7 RNs** estão no service e produzem mensagem amigável ao usuário.
3. Todos os **7 RSs** estão verificáveis (login funcional, 403 ao trocar id na URL, menus por perfil).
4. As **10 telas** estão implementadas com Thymeleaf.
5. Os **5 RTs** estão atendidos (camadas, consulta derivada + paginada, Bean Validation, seed, README).
6. As **6 entidades** têm os relacionamentos obrigatórios e a `uniqueConstraint` em `Inscricao`.

## 12. Notas de implementação do PDF (resumo)

- Evento em `RASCUNHO` não aparece na home nem aceita inscrição — a transição é `RASCUNHO → PUBLICADO → ENCERRADO`.
- Certificado é página derivada (não persistida).
- `java.time` em todas as datas.
- Autorização de dono (RS05/RS06) é checagem no **service**, mapeada para **403**.
- Seed de usuários usa BCrypt no `DataInitializer`, nunca senha em texto.

---

*Documento destilado do PDF do professor em ⟨data⟩. Em caso de divergência com o PDF, o PDF vence.*