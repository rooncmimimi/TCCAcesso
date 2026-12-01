-- =====================================================================
-- 0016_foto_da_conta_de_empresa.sql
--
-- A foto da conta de uma empresa passa a ser o logotipo dela, em todo lugar.
--
-- O QUE FAZ
--   Para cada empresa que já tem logotipo e cuja conta (`usuarios`) ainda está SEM foto, copia o
--   logotipo para `usuarios.foto_perfil`. Só atualiza linhas. Não cria nem remove nada, não mexe em
--   conta que já tem foto e não toca em `empresas`.
--
-- POR QUE EXISTE
--   O logotipo mora em `empresas.logo`, mas o cabeçalho, o feed, os comentários e a busca mostram
--   `usuarios.foto_perfil`, que na conta de empresa ficava vazio. Resultado: a foto só aparecia na
--   página da própria empresa. A partir desta versão o servidor grava os dois juntos quando a
--   empresa troca o logotipo (`EmpresaService.atualizar`); esta migration só conserta as que já
--   existiam.
--
-- O VALOR COPIADO
--   É o valor guardado, sem resolver: tanto o caminho relativo ("empresas/<id>/<arquivo>.jpg") quanto
--   a URL completa funcionam, porque o servidor resolve os dois na leitura.
--
-- É REPETÍVEL
--   Rodar de novo não muda nada: depois da primeira vez, nenhuma conta com logotipo fica sem foto.
--
-- COMO VOLTAR ATRÁS
--   Não é preciso: a coluna só ganhou um valor que a conta já devia ter. Se for mesmo necessário,
--   `UPDATE public.usuarios u SET foto_perfil = NULL FROM public.empresas e
--      WHERE e.usuario_id = u.id AND u.foto_perfil = e.logo;`
-- =====================================================================

UPDATE public.usuarios u
   SET foto_perfil = e.logo
  FROM public.empresas e
 WHERE e.usuario_id = u.id
   AND e.logo IS NOT NULL
   AND u.foto_perfil IS NULL;
