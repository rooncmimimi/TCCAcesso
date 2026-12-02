-- =====================================================================
-- 0017_mencoes_em_publicacoes_e_comentarios.sql
--
-- Marcar perfis ("@Nome") em publicações e comentários.
--
-- O QUE FAZ
--   Acrescenta a coluna `mencoes` (jsonb, padrão `[]`) em `postagens` e em `comentarios`. Cada item é
--   `{ "usuarioId": "<uuid>", "nome": "<nome no momento da marcação>" }`. O texto da publicação
--   continua sendo texto puro, com "@Nome" escrito normalmente; a lista diz QUAIS dessas marcações
--   são links para um perfil.
--
-- POR QUE UMA COLUNA E NÃO UM CÓDIGO DENTRO DO TEXTO
--   Texto puro continua legível na busca, nas notificações, na moderação e na tradução automática.
--   Um código no meio do texto (como "@[Nome](id)") apareceria cru em todos esses lugares e seria
--   estragado pelo tradutor.
--
-- É REPETÍVEL
--   `IF NOT EXISTS`: rodar de novo não muda nada. As linhas que já existem ficam com `[]` (sem
--   marcações), então nada que já foi publicado muda de aparência.
--
-- COMO VOLTAR ATRÁS
--   ALTER TABLE public.postagens   DROP COLUMN IF EXISTS mencoes;
--   ALTER TABLE public.comentarios DROP COLUMN IF EXISTS mencoes;
--   (as marcações somem; o texto das publicações e dos comentários não muda)
-- =====================================================================

ALTER TABLE public.postagens
    ADD COLUMN IF NOT EXISTS mencoes jsonb NOT NULL DEFAULT '[]'::jsonb;

ALTER TABLE public.comentarios
    ADD COLUMN IF NOT EXISTS mencoes jsonb NOT NULL DEFAULT '[]'::jsonb;
