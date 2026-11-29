-- =============================================================================
-- verificação-banco.sql — auditoria da Fase 1 (EventIF)
-- Rode contra o schema public do banco "eventif" no PostgreSQL.
-- Cada bloco é independente; execute com Ctrl+Enter no DBeaver.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- [1] Listar as 7 tabelas esperadas
--     Esperado: atividade, categoria, evento, inscricao, perfil, usuario,
--               usuario_perfil
-- -----------------------------------------------------------------------------
SELECT table_name
FROM information_schema.tables
WHERE table_schema = 'public'
  AND table_type = 'BASE TABLE'
ORDER BY table_name;

-- -----------------------------------------------------------------------------
-- [2] Constraint UNIQUE da Inscricao (prova de RN04 no banco)
--     Esperado: 2 linhas — usuario_id (pos 1) e atividade_id (pos 2)
-- -----------------------------------------------------------------------------
SELECT constraint_name, column_name, ordinal_position
FROM information_schema.key_column_usage
WHERE table_name = 'inscricao'
  AND constraint_name = 'uk_inscricao_usuario_atividade'
ORDER BY ordinal_position;

-- -----------------------------------------------------------------------------
-- [3] Índice único em usuario.email (prova de RN01 no banco)
--     Esperado: um índice com "CREATE UNIQUE INDEX ... (email)"
-- -----------------------------------------------------------------------------
SELECT indexname, indexdef
FROM pg_indexes
WHERE schemaname = 'public'
  AND tablename = 'usuario'
ORDER BY indexname;

-- -----------------------------------------------------------------------------
-- [4] Tipos de data (prova das decisões LocalDate x LocalDateTime)
--     Esperado:
--       atividade.inicio / atividade.fim  → timestamp without time zone
--       evento.data_inicio / data_fim     → date
-- -----------------------------------------------------------------------------
SELECT table_name, column_name, data_type
FROM information_schema.columns
WHERE table_schema = 'public'
  AND column_name IN ('data_inicio', 'data_fim', 'inicio', 'fim')
ORDER BY table_name, column_name;

-- -----------------------------------------------------------------------------
-- [5] Chaves estrangeiras (prova dos relacionamentos @ManyToOne / @ManyToMany)
--     Esperado: 7 FKs
--       evento.organizador_id     → usuario.id
--       evento.categoria_id       → categoria.id
--       atividade.evento_id       → evento.id
--       inscricao.usuario_id      → usuario.id
--       inscricao.atividade_id    → atividade.id
--       usuario_perfil.usuario_id → usuario.id
--       usuario_perfil.perfil_id  → perfil.id
-- -----------------------------------------------------------------------------
SELECT
    tc.table_name          AS origem,
    kcu.column_name        AS coluna_fk,
    ccu.table_name         AS tabela_referenciada,
    ccu.column_name        AS coluna_referenciada
FROM information_schema.table_constraints AS tc
JOIN information_schema.key_column_usage AS kcu
  ON tc.constraint_name = kcu.constraint_name
 AND tc.table_schema    = kcu.table_schema
JOIN information_schema.constraint_column_usage AS ccu
  ON ccu.constraint_name = tc.constraint_name
 AND ccu.table_schema    = tc.table_schema
WHERE tc.constraint_type = 'FOREIGN KEY'
  AND tc.table_schema    = 'public'
ORDER BY tc.table_name, kcu.column_name;

-- -----------------------------------------------------------------------------
-- [6] Estratégia de geração de id (prova do @GeneratedValue(IDENTITY))
--     Esperado: is_identity = YES e identity_generation = BY DEFAULT
-- -----------------------------------------------------------------------------
SELECT table_name, column_name, data_type, is_identity, identity_generation
FROM information_schema.columns
WHERE table_schema = 'public'
  AND column_name = 'id'
ORDER BY table_name;

-- -----------------------------------------------------------------------------
-- [7] Sanidade final — contagem de colunas por tabela
--     Ajuda a detectar mapeamento faltando (ex.: campo sem @Column)
--     Esperado (mínimo):
--       usuario    = 5   (id, nome, email, senha, ativo)
--       perfil     = 2   (id, nome)
--       categoria  = 2   (id, nome)
--       evento     = 8   (id, titulo, descricao, local, data_inicio,
--                         data_fim, status, organizador_id, categoria_id)
--       atividade  = 9   (id, titulo, tipo, ministrante, inicio, fim,
--                         carga_horaria, vagas, evento_id)
--       inscricao  = 4   (id, data_hora, presente, usuario_id, atividade_id)
--       usuario_perfil = 2
-- -----------------------------------------------------------------------------
SELECT table_name, COUNT(*) AS qtd_colunas
FROM information_schema.columns
WHERE table_schema = 'public'
GROUP BY table_name
ORDER BY table_name;
-- [9] Constraint de status do Evento (após adição de CANCELADO)
SELECT pg_get_constraintdef(oid) AS definicao
FROM pg_constraint
WHERE conname = 'evento_status_check';