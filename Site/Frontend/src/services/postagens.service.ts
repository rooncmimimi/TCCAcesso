import clienteApi from "./api";
import { buscarPaginado, type Paginado } from "./http";
import { prepararImagemParaDescricao } from "@/lib/imagemParaDescricao";
import type { CodigoIdioma } from "@/i18n/idiomas";
import type { ComentarioCompleto, ItemLinhaDoTempo, Mencao, PostagemCompleta } from "@/types";

export interface FiltroFeed {
  page?: number;
  limit?: number;
  usuarioId?: string;
  busca?: string;
  [chave: string]: unknown;
}

export interface NovaPostagem {
  conteudo: string;
  publica?: boolean;
  /** Arquivos enviados junto da publicação (até 4). */
  anexos?: File[];
  /** Descrição acessível de cada anexo, no mesmo índice de `anexos` (string vazia = sem descrição). */
  descricoesAnexos?: string[];
  /** Perfis marcados com "@Nome" no texto. O servidor confere cada um antes de gravar. */
  mencoes?: Mencao[];
}

/** Feed: publicações, curtidas, comentários, respostas e compartilhamentos. */
export const postagensService = {
  async listar(filtro: FiltroFeed = {}): Promise<Paginado<PostagemCompleta>> {
    return buscarPaginado<PostagemCompleta>("/postagens", "postagens", filtro);
  },

  /** Linha do tempo de um perfil: publicações e compartilhamentos intercalados por data. */
  async listarLinhaDoTempo(
    usuarioId: string,
    params: { page?: number; limit?: number } = {},
  ): Promise<Paginado<ItemLinhaDoTempo>> {
    return buscarPaginado<ItemLinhaDoTempo>(
      `/postagens/usuario/${usuarioId}/linha-do-tempo`,
      "itens",
      params,
    );
  },

  async detalhar(id: string): Promise<PostagemCompleta> {
    const { data } = await clienteApi.get<{ postagem: PostagemCompleta }>(`/postagens/${id}`);
    return data.postagem;
  },

  async criar({ conteudo, publica = true, anexos = [], descricoesAnexos = [], mencoes = [] }: NovaPostagem): Promise<PostagemCompleta> {
    const form = new FormData();
    form.append("conteudo", conteudo);
    form.append("publica", String(publica));
    if (mencoes.length > 0) form.append("mencoes", JSON.stringify(mencoes));
    // O campo precisa se chamar "arquivos": é o nome que o Multer espera
    // em `uploadAnexos.array("arquivos", 4)` (Site/Backend/src/routes/postagemRoutes.js).
    anexos.slice(0, 4).forEach((arquivo) => form.append("arquivos", arquivo));
    // Multipart não tem array nativo, então as descrições vão como JSON, uma por anexo, no mesmo
    // índice. O backend (`PostagemService.interpretarDescricoesAnexos`) faz o parse sem deixar um
    // valor inválido quebrar a publicação.
    if (descricoesAnexos.some((d) => d.trim())) {
      form.append("descricoesAnexos", JSON.stringify(descricoesAnexos.slice(0, 4)));
    }

    const { data } = await clienteApi.post<{ postagem: PostagemCompleta }>("/postagens", form, {
      headers: { "Content-Type": "multipart/form-data" },
    });
    return data.postagem;
  },

  async atualizar(id: string, payload: { conteudo?: string; publica?: boolean; mencoes?: Mencao[] }): Promise<PostagemCompleta> {
    const { data } = await clienteApi.put<{ postagem: PostagemCompleta }>(`/postagens/${id}`, payload);
    return data.postagem;
  },

  async remover(id: string): Promise<void> {
    await clienteApi.delete(`/postagens/${id}`);
  },

  /** Edita só a descrição acessível de um anexo já publicado, nunca o arquivo em si. */
  async atualizarDescricaoAnexo(
    postagemId: string,
    anexoId: string,
    descricao: string,
  ): Promise<PostagemCompleta> {
    const { data } = await clienteApi.patch<{ postagem: PostagemCompleta }>(
      `/postagens/${postagemId}/anexos/${anexoId}`,
      { descricao: descricao.trim() || null },
    );
    return data.postagem;
  },

  /**
   * URL de download de um anexo, gerada a cada clique (nunca reaproveita a URL de exibição da
   * tela). O backend reautoriza do zero e devolve uma URL curta com download forçado
   * (`Content-Disposition: attachment`).
   */
  async urlDownloadAnexo(postagemId: string, anexoId: string): Promise<string> {
    const { data } = await clienteApi.get<{ url: string }>(
      `/postagens/${postagemId}/anexos/${anexoId}/download`,
    );
    return data.url;
  },

  /**
   * Sugestão de descrição por IA (OpenRouter): nunca salva nada sozinha,
   * só devolve um texto para o usuário revisar. A imagem só é enviada
   * quando esta função é chamada (nunca automaticamente).
   */
  async sugerirDescricao(imagem: File | Blob, idioma: CodigoIdioma): Promise<string> {
    // Reduz a imagem e acerta o tipo declarado antes de enviar (ver imagemParaDescricao).
    const { arquivo, nome } = await prepararImagemParaDescricao(imagem);

    const form = new FormData();
    form.append("imagem", arquivo, nome);
    // A descrição alternativa sai no idioma em que a pessoa está usando o Site.
    form.append("idioma", idioma);

    const { data } = await clienteApi.post<{ descricao: string }>("/postagens/anexos/sugerir-descricao", form, {
      headers: { "Content-Type": "multipart/form-data" },
      // O servidor tenta um modelo gratuito por vez, com orçamento de 40 s. O limite padrão da
      // instância (20 s) desistiria antes de ele responder, e a pessoa veria "erro de rede"
      // mesmo quando a descrição estava a caminho.
      timeout: 50_000,
    });
    return data.descricao;
  },

  /**
   * Se a sugestão por IA está configurada no servidor. Sem a chave da OpenRouter o Site não
   * oferece o botão, em vez de levar a pessoa a um erro.
   */
  async sugestaoDeDescricaoDisponivel(): Promise<boolean> {
    const { data } = await clienteApi.get<{ disponivel: boolean }>(
      "/postagens/anexos/sugerir-descricao/disponibilidade",
    );
    return Boolean(data.disponivel);
  },

  /* Curtidas */
  async alternarCurtida(postagemId: string): Promise<{ curtido: boolean; totalCurtidas: number }> {
    const { data } = await clienteApi.post<{ curtido: boolean; totalCurtidas: number }>(
      `/postagens/${postagemId}/curtidas`,
    );
    return { curtido: Boolean(data.curtido), totalCurtidas: Number(data.totalCurtidas ?? 0) };
  },

  async listarCurtidas(postagemId: string, params: { page?: number; limit?: number } = {}) {
    return buscarPaginado("/postagens/" + postagemId + "/curtidas", "curtidas", params);
  },

  /* Comentários */
  async listarComentarios(
    postagemId: string,
    params: { page?: number; limit?: number } = {},
  ): Promise<Paginado<ComentarioCompleto>> {
    return buscarPaginado<ComentarioCompleto>(
      `/postagens/${postagemId}/comentarios`,
      "comentarios",
      params,
    );
  },

  async comentar(
    postagemId: string,
    comentario: string,
    comentarioPaiId?: string | null,
    mencoes: Mencao[] = [],
  ): Promise<ComentarioCompleto> {
    const { data } = await clienteApi.post<{ comentario: ComentarioCompleto }>(
      `/postagens/${postagemId}/comentarios`,
      { comentario, comentarioPaiId: comentarioPaiId ?? null, mencoes },
    );
    return data.comentario;
  },

  async removerComentario(comentarioId: string): Promise<void> {
    await clienteApi.delete(`/comentarios/${comentarioId}`);
  },

  /* Compartilhamentos */
  async compartilhar(postagemId: string, comentario?: string) {
    const { data } = await clienteApi.post(`/compartilhamentos/postagem/${postagemId}`, {
      comentario: comentario ?? null,
    });
    return data;
  },

  async listarCompartilhamentos(postagemId: string, params: { page?: number; limit?: number } = {}) {
    return buscarPaginado(`/compartilhamentos/postagem/${postagemId}`, "compartilhamentos", params);
  },


  async removerCompartilhamento(id: string): Promise<void> {
    await clienteApi.delete(`/compartilhamentos/${id}`);
  },
};

export default postagensService;
