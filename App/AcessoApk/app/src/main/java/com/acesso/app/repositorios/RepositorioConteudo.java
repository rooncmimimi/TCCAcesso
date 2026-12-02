package com.acesso.app.repositorios;

import com.acesso.app.modelos.Candidatura;
import com.acesso.app.modelos.EscolhaDeCompartilhamento;
import com.acesso.app.modelos.ItemBusca;
import com.acesso.app.modelos.NovaPublicacao;
import com.acesso.app.modelos.OpcoesDeCompartilhamento;
import com.acesso.app.modelos.PerfilParaMarcar;
import com.acesso.app.modelos.PerfilConta;
import com.acesso.app.modelos.PreviaDaCandidatura;
import com.acesso.app.modelos.Publicacao;
import com.acesso.app.modelos.ResumoEmpresa;
import com.acesso.app.modelos.SessaoUsuario;
import com.acesso.app.modelos.Vaga;

import java.util.List;

/**
 * Conteúdo das abas (feed, vagas, painel da empresa, pesquisa e publicação).
 * Cada método indica a rota da API do Site que vai alimentá-lo. Enquanto essa
 * integração não existe, FabricaRepositorios entrega {@link RepositorioConteudoPendente},
 * que avisa na tela que o conteúdo depende da API (nada é inventado como se fosse real).
 */
public interface RepositorioConteudo {

    /** GET /api/postagens (feed paginado). */
    void listarPublicacoes(SessaoUsuario sessao, RetornoRepositorio<List<Publicacao>> retorno);

    /** GET /api/postagens?hashtag=tag: as publicações que usam a hashtag (palavra inteira, sem diferenciar caixa nem acento). */
    default void listarPublicacoesDaHashtag(SessaoUsuario sessao, String tag, RetornoRepositorio<List<Publicacao>> retorno) {
        retorno.aoConcluir(new java.util.ArrayList<>());
    }

    /** GET /api/vagas?q=&modalidade=&publicoAlvo= (mesmos filtros da página de vagas do Site). */
    void listarVagas(SessaoUsuario sessao, String busca, String modalidade, String publicoAlvo,
                     RetornoRepositorio<List<Vaga>> retorno);

    /** GET /api/dashboard/empresa e GET /api/vagas/minhas (painel da empresa). */
    void carregarResumoEmpresa(SessaoUsuario sessao, RetornoRepositorio<ResumoEmpresa> retorno);

    /** GET /api/busca?q=&tipo= */
    void buscar(SessaoUsuario sessao, String termo, ItemBusca.Categoria categoria,
                RetornoRepositorio<List<ItemBusca>> retorno);

    /** POST /api/postagens { conteudo } */
    void publicar(SessaoUsuario sessao, String conteudo, RetornoRepositorio<Void> retorno);

    /**
     * POST /api/postagens (multipart): texto, fotos ou vídeos com a descrição de cada um e os perfis marcados.
     * Sem integração, só o texto é aproveitado.
     */
    default void publicar(SessaoUsuario sessao, NovaPublicacao publicacao, RetornoRepositorio<Void> retorno) {
        publicar(sessao, publicacao.conteudo, retorno);
    }

    /**
     * GET /api/postagens/usuario/:usuarioId/linha-do-tempo: as publicações e os compartilhamentos de um perfil,
     * intercalados por data (mais recente primeiro). Sem integração, a lista vem vazia.
     */
    default void linhaDoTempo(SessaoUsuario sessao, String usuarioId,
                              RetornoRepositorio<List<com.acesso.app.modelos.ItemLinhaDoTempo>> retorno) {
        retorno.aoConcluir(new java.util.ArrayList<>());
    }

    /**
     * POST /api/compartilhamentos/postagem/:id { comentario? }: compartilha a publicação no perfil de quem está
     * logado. Sem integração, falha com um aviso (nada é compartilhado de mentira).
     */
    default void compartilhar(SessaoUsuario sessao, String publicacaoId, String comentario,
                              RetornoRepositorio<Void> retorno) {
        retorno.aoFalhar("Compartilhar depende da conexão com o servidor.");
    }

    /**
     * POST /api/traducoes { textos, origem, destino }: traduz conteúdo público (publicação, comentário) pelo servidor,
     * na mesma ordem. Sem integração, devolve os textos como estão.
     */
    default void traduzir(SessaoUsuario sessao, List<String> textos, String origem, String destino,
                          RetornoRepositorio<List<String>> retorno) {
        retorno.aoConcluir(textos);
    }

    /** GET /api/busca/mencoes?q=: até 6 perfis para marcar com "@". */
    default void perfisParaMarcar(SessaoUsuario sessao, String termo, RetornoRepositorio<List<PerfilParaMarcar>> retorno) {
        retorno.aoConcluir(new java.util.ArrayList<>());
    }

    /** POST /api/vagas (só empresa aprovada) */
    void criarVaga(SessaoUsuario sessao, Vaga vaga, RetornoRepositorio<Void> retorno);

    /**
     * Perfil da conta logada: GET /api/perfil/candidatos/usuario/:id (pessoa, com experiências, formação e
     * competências) ou GET /api/empresas/me (empresa). Só leitura.
     */
    void carregarPerfil(SessaoUsuario sessao, RetornoRepositorio<PerfilConta> retorno);

    /**
     * Perfil de outra conta: GET /api/perfil/usuario/:id para saber o tipo e, em seguida,
     * GET /api/perfil/candidatos/usuario/:id ou GET /api/empresas/usuario/:id.
     */
    void carregarPerfilDeUsuario(SessaoUsuario sessao, String usuarioId, RetornoRepositorio<PerfilConta> retorno);

    /** GET /api/vagas/:id */
    void obterVaga(SessaoUsuario sessao, String vagaId, RetornoRepositorio<Vaga> retorno);

    /** POST /api/vagas/:vagaId/candidaturas { mensagem? } (só pessoa candidata; a API recusa repetida com 409). */
    void candidatar(SessaoUsuario sessao, String vagaId, String mensagem, RetornoRepositorio<Void> retorno);

    /**
     * GET /api/minha-acessibilidade: o que a pessoa registrou no site e pode escolher compartilhar na candidatura.
     * Sem integração (demonstração), não há nada a compartilhar.
     */
    default void obterOpcoesDeCompartilhamento(SessaoUsuario sessao, RetornoRepositorio<OpcoesDeCompartilhamento> retorno) {
        retorno.aoConcluir(new OpcoesDeCompartilhamento());
    }

    /** POST /api/vagas/:vagaId/candidaturas/previa { compartilhar }: o que a empresa receberia; não envia nada. */
    default void previaDaCandidatura(SessaoUsuario sessao, String vagaId, EscolhaDeCompartilhamento escolha,
                                     RetornoRepositorio<PreviaDaCandidatura> retorno) {
        retorno.aoFalhar("A prévia depende da API do ACESSO.");
    }

    /**
     * POST /api/vagas/:vagaId/candidaturas { mensagem?, compartilhar?, aceita? }. Sem escolha de compartilhamento
     * é a candidatura de sempre.
     */
    default void candidatar(SessaoUsuario sessao, String vagaId, String mensagem, EscolhaDeCompartilhamento escolha,
                            boolean aceita, RetornoRepositorio<Void> retorno) {
        candidatar(sessao, vagaId, mensagem, retorno);
    }

    /** GET /api/candidaturas/minhas */
    void listarCandidaturas(SessaoUsuario sessao, RetornoRepositorio<List<Candidatura>> retorno);

    /** POST /api/postagens/:id/curtidas: a mesma rota curte e descurte. */
    void curtir(SessaoUsuario sessao, String publicacaoId, RetornoRepositorio<Publicacao.Curtida> retorno);
}
