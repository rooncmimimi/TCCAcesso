import { tx } from "@/i18n/frases";

/**
 * Como a pessoa lê os valores que o banco guarda. "hibrido", "em_analise" ou "aprovar_empresa" são
 * identificadores: sem acento, em minúscula e com sublinhado. Nenhuma tela deve mostrá-los crus.
 *
 * Cada entrada é uma função para o texto sair no idioma do momento em que é desenhado.
 */
const VALORES: Record<string, () => string> = {
  aberta: () => tx("Aberta"),
  pausada: () => tx("Pausada"),
  encerrada: () => tx("Encerrada"),
  presencial: () => tx("Presencial"),
  hibrido: () => tx("Híbrido"),
  remoto: () => tx("Remoto"),
  candidato: () => tx("Candidato"),
  empresa: () => tx("Empresa"),
  administrador: () => tx("Administrador"),
  pendente: () => tx("Pendente"),
  aprovada: () => tx("Aprovada"),
  reprovada: () => tx("Reprovada"),
  suspensa: () => tx("Suspensa"),
  em_analise: () => tx("Em análise"),
  aceita: () => tx("Aceita"),
  aprovado: () => tx("Aprovado"),
  recusada: () => tx("Recusada"),
  resolvida: () => tx("Resolvida"),
  rejeitada: () => tx("Rejeitada"),
  arquivada: () => tx("Arquivada"),
  descartada: () => tx("Descartada"),
  contratado: () => tx("Contratado"),
  reprovado: () => tx("Reprovado"),
  cancelada: () => tx("Cancelada"),
  postagem: () => tx("Postagem"),
  comentario: () => tx("Comentário"),
  usuario: () => tx("Usuário"),
  mensagem: () => tx("Mensagem"),
  conversa: () => tx("Conversa"),
  vaga: () => tx("Vaga"),
  denuncia: () => tx("Denúncia"),
  candidatura: () => tx("Candidatura"),
  solicitacao_seguimento: () => tx("Solicitação para seguir"),
  imagem: () => tx("Imagem"),
  video: () => tx("Vídeo"),
  documento: () => tx("Documento"),
};

/** As ações que a administração e o sistema gravam na auditoria. */
const ACOES: Record<string, () => string> = {
  aprovar_empresa: () => tx("Aprovar empresa"),
  reprovar_empresa: () => tx("Reprovar empresa"),
  suspender_empresa: () => tx("Suspender empresa"),
  reativar_empresa: () => tx("Reativar empresa"),
  verificar_empresa: () => tx("Verificar empresa"),
  remover_verificacao_empresa: () => tx("Remover verificação de empresa"),
  bloquear_usuario: () => tx("Bloquear usuário"),
  reativar_usuario: () => tx("Reativar usuário"),
  ativar_usuario: () => tx("Ativar usuário"),
  desativar_usuario: () => tx("Desativar usuário"),
  excluir_usuario: () => tx("Excluir usuário"),
  criar_vaga: () => tx("Criar vaga"),
  alterar_status_vaga: () => tx("Alterar situação de vaga"),
  ocultar_vaga: () => tx("Ocultar vaga"),
  reexibir_vaga: () => tx("Reexibir vaga"),
  excluir_vaga: () => tx("Excluir vaga"),
  verificar_acessibilidade_fisica: () => tx("Verificar acessibilidade física"),
  desfazer_verificacao_acessibilidade_fisica: () => tx("Desfazer verificação de acessibilidade física"),
  remover_postagem: () => tx("Remover postagem"),
  remover_comentario: () => tx("Remover comentário"),
  atribuir_denuncia: () => tx("Atribuir denúncia"),
  resolver_denuncia: () => tx("Resolver denúncia"),
  rejeitar_denuncia: () => tx("Rejeitar denúncia"),
  arquivar_denuncia: () => tx("Arquivar denúncia"),
  visualizar_mensagem_denunciada: () => tx("Ver mensagem denunciada"),
  adaptacoes_autorizadas: () => tx("Adaptações autorizadas"),
  adaptacoes_editadas: () => tx("Adaptações editadas"),
  adaptacoes_respondidas: () => tx("Adaptações respondidas"),
  adaptacoes_retiradas: () => tx("Adaptações retiradas"),
  adaptacoes_encerradas: () => tx("Adaptações encerradas"),
};

/** Os códigos de ação conhecidos, para o filtro dos registros de auditoria. */
export const CODIGOS_DE_ACAO = Object.keys(ACOES);

/** Valor desconhecido ainda sai legível: sem sublinhado e com a primeira letra maiúscula. */
const legivel = (valor: string) => {
  const texto = valor.replace(/_/g, " ");

  return texto.charAt(0).toUpperCase() + texto.slice(1);
};

export function rotuloDoValor(valor: string): string {
  return VALORES[valor]?.() ?? legivel(valor);
}

export function rotuloDaAcao(codigo: string): string {
  return ACOES[codigo]?.() ?? legivel(codigo);
}
