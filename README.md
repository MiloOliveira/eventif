# EventIF

Sistema de Gestão de Eventos Acadêmicos do IFCE Campus Fortaleza.
Trabalho da disciplina **Tópicos em Java para a Web** (Prof. Corneli
Gomes Furtado Júnior).

**Integrante:** Valdemir Cavalcante de Oliveira Junior

---

## Pré-requisitos

- **Java 21** (JDK) — para rodar o projeto fora do Docker
- **Maven 3.9+** — para rodar o projeto fora do Docker
- **Docker** (Docker Desktop no Windows/Mac ou Docker Engine no Linux) + **Docker Compose v2**
- **PostgreSQL 16** — apenas se rodar fora do Docker (o compose já provê)

Verificar versões:
java -version # deve mostrar 21.x
mvn -v # deve mostrar 3.9+
docker --version # deve mostrar 24+
docker compose version

---

## Como rodar (Docker — recomendado)

Na raiz do projeto:
docker compose up --build

text

Aguarde ~30s. Quando o log mostrar `Started EventifApplication`, acesse:
http://localhost:8080

Para parar (mantendo os dados):
docker compose down

Para parar E apagar os dados do banco:
docker compose down -v

### Como rodar sem Docker (alternativo)

Necessário ter JDK 21, Maven 3.9+ e um PostgreSQL 16 rodando em localhost:5432
com database `eventif`, user `postgres`, password `postgres`.

mvn spring-boot:run

(A variável `spring.profiles.active` já vem como `dev` por padrão no
application.yml, e o `application-dev.yml` aponta para localhost:5432.
Se quiser subir o Postgres sem Docker: `docker run -d -p 5432:5432
-e POSTGRES_DB=eventif -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres postgres:16`.)

URL de acesso: http://localhost:8080

---

## Variáveis de ambiente

Em Docker (já configuradas no docker-compose.yml), para customizar:

| Variável | Default | Descrição |
|---|---|---|
| `DB_HOST` | `db` (no compose) | Host do PostgreSQL |
| `DB_PORT` | `5432` | Porta do PostgreSQL |
| `DB_NAME` | `eventif` | Nome do database |
| `DB_USER` | `postgres` | Usuário do banco |
| `DB_PASS` | `postgres` | Senha do banco |
| `SPRING_PROFILES_ACTIVE` | `prod` (no compose) | Perfil do Spring |

Para sobrescrever, edite o `docker-compose.yml` ou rode:
DB_PASS=minhasenha docker compose up

---

## Usuários de teste

Criados automaticamente no primeiro boot pelo `DataInitializer`.

| Perfil | Email | Senha | O que pode fazer |
|---|---|---|---|
| Administrador | `admin@eventif.local` | `admin123` | Categorias, usuários |
| Organizador | `organizador@eventif.local` | `organizador123` | Seus eventos, atividades, presenças |
| Participante | `participante@eventif.local` | `participante123` | Inscrever-se, certificados |

**Importante:** o participante já vem com uma inscrição no evento
ENCERRADO (com presença marcada) para testar o certificado imediatamente
via `/minhas-inscricoes` → "Ver certificado". O evento PUBLICADO pode
ser usado para testar inscrição/cancelamento.

O organizador já vem com 2 eventos seed: 1 PUBLICADO (datas futuras) e
1 ENCERRADO (datas passadas).

**Para testar a lista de espera:** encha as vagas de uma atividade com o
participante e uma segunda conta; a próxima tentativa entra na lista;
cancele a inscrição de alguém e o primeiro da lista é promovido
automaticamente.

---

## Estrutura do projeto

Camadas: `controller → service → repository`, sem regra de negócio no
controller (RT01).
br.edu.ifce.eventif
├── config SecurityConfig, DataInitializer
├── controller Controllers MVC (SSR com Thymeleaf)
├── domain
│ ├── entity Usuario, Perfil, Categoria, Evento, Atividade, Inscricao, ListaEspera
│ └── enums StatusEvento, TipoAtividade, RoleNome
├── dto Formulários com Bean Validation + DTOs de view (inclui ListaEsperaDTO)
├── repository Interfaces Spring Data (derivações + @EntityGraph; inclui ListaEsperaRepository)
├── security UsuarioUserDetails, UsuarioDetailsService
└── service Regras de negócio (RN01–RN07)
└── exception BusinessException, AcessoNegadoException

**Templates Thymeleaf** em `src/main/resources/templates/`:
- `home.html` (eventos PUBLICADOS paginados + filtro)
- `evento/detalhe.html` (detalhe público com atividades)
- `login.html`, `cadastro.html`
- `minhas-inscricoes.html`, `certificado.html`
- `organizador/eventos.html`, `organizador/evento-form.html`
- `organizador/atividades.html`, `organizador/atividade-form.html`
- `organizador/inscritos.html` (presença)
- `admin/categorias.html`, `admin/categoria-form.html`, `admin/usuarios.html`
- `fragments/layout.html` (header, footer, flash)
- `error/403.html`, `error/404.html`, `error/500.html`

---

## Requisitos atendidos

- **14 RFs** implementados (RF01–RF14)
- **7 RNs** no service com mensagem amigável (RN01–RN07)
- **7 RSs** — login BCrypt, autorização por URL, dono do registro (403
  ao trocar id na URL), menus por perfil (sec:authorize), admin criado
  no boot
- **10+ telas** Thymeleaf com layout único via fragments
- **Consultas derivadas** (`findByStatus`, `findByStatusAndCategoriaId`,
  `findByOrganizadorId...`) + **paginação** na home
- **Bean Validation** nos DTOs (`@NotBlank`, `@Email`, `@AssertTrue`,
  `@Positive`)
- **Seed** na subida (idempotente, `@Profile("!test")`)
- **Testes** unitários com Mockito cobrindo RN01–RN07 + RS05/RS06

---

## Extras

- ✅ **EX01 — Lista de espera com promoção automática no cancelamento**
  (`ListaEspera`, `ListaEsperaRepository`, `ListaEsperaDTO`,
  `InscricaoService.inscrever`/`cancelar` → `promoverDaListaDeEspera`)
- ✅ **EX02 — Bloqueio de inscrição em atividades com horário sobreposto**
  (`InscricaoService.validarSobreposicaoHoraria`, chamada antes de
  RN05/lista de espera em `inscrever`)
- ✅ **EX04 — Testes JUnit de ≥ 3 regras de negócio** (RN03, RN04, RN05
  em `InscricaoServiceTest`; EX01 e EX02 cobertos na mesma classe;
  também cobertos RN01, RN02, RN06, RN07 nas respectivas classes de
  teste)
- ⏳ **EX03 — Certificado em PDF** (não implementado; versão atual é
  HTML imprimível via CSS `@media print`)

---

## Testes
mvn test

Cobre 11 classes de teste:
- `DominioSmokeTest` (Fase 1)
- `SegurancaSmokeTest` (Fase 2)
- `UsuarioServiceTest` (Fases 3 e 4)
- `CategoriaServiceTest` (Fase 4)
- `EventoServiceTest` (Fases 5 e 5.5)
- `AtividadeServiceTest` (Fase 6)
- `InscricaoServiceTest` (Fase 7 — cobre RN03, RN04, RN05, RN06, RS06
  + EX01 (lista de espera/promoção), EX02 (sobreposição), EX04)


## Notas de implementação

- **Sem Lombok** — getters/setters explícitos, decisão pedagógica.
- **DTO nos controllers** — entidade nunca recebe dados do form direto.
- **`spring-boot-docker-compose` em dev** — `mvn spring-boot:run` sobe
  o Postgres automaticamente via `compose.yaml`. Desabilitado em prod
  (`application-prod.yml`).
- **`ddl-auto: update`** — o Hibernate cria o schema no primeiro boot.
  Em produção real, migrações versionadas (Flyway/Liquibase) seriam
  usadas.
- **Certificado é derivado sob demanda** — não há tabela `certificado`;
  o documento é montado a partir de `Inscricao(presente=true)` +
  `Evento(ENCERRADO)` + `Atividade`.

## Licença

Trabalho acadêmico — IFCE Campus Maracanaú, 2026.