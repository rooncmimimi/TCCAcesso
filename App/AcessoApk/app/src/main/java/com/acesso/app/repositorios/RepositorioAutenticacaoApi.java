package com.acesso.app.repositorios;

import android.content.Context;

import com.acesso.app.modelos.DadosCadastroEmpresa;
import com.acesso.app.modelos.DadosCadastroPessoa;
import com.acesso.app.modelos.ResultadoCadastro;
import com.acesso.app.modelos.ResultadoLogin;
import com.acesso.app.modelos.SessaoUsuario;
import com.acesso.app.modelos.TipoConta;
import com.acesso.app.servicos.ClienteApi;
import com.acesso.app.servicos.ClienteHttp;
import com.acesso.app.servicos.CodigosErro;
import com.acesso.app.servicos.FalhaHttp;
import com.acesso.app.servicos.MensagensErro;
import com.acesso.app.servicos.TradutorErrosApi;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.function.Supplier;

import okhttp3.Request;
import okhttp3.RequestBody;

/**
 * Autenticação pela API do Site (Site/Backend, rotas /api/auth em autenticacaoRoutes.js).
 * É o mesmo login do site: as contas ficam na tabela usuarios (com candidatos ou empresas),
 * a senha é guardada com bcrypt no servidor e a sessão é um JWT curto + refresh token rotativo.
 *
 * Os formatos de envio e resposta seguem o código da API (AutenticacaoController e
 * AutenticacaoService). Ainda não foi testado contra a API rodando: veja o passo a passo
 * em docs/PLANEJAMENTO_BACKEND.md.
 */
public class RepositorioAutenticacaoApi implements RepositorioAutenticacao {

    public static final String ORIGEM = "api";

    static final String TIPO_NAO_SUPORTADO =
            "Esta conta é de administração. Use o painel administrativo pelo site.";

    /** Usado só se o token não informar quando expira; a API emite tokens de 30 minutos por padrão. */
    private static final long VALIDADE_PADRAO_MILLIS = 15 * 60 * 1000;

    private final ExecutorHttp executor;
    private final ExecutorHttp executorRenovacao;
    private final ExecutorHttp executorSessao;

    public RepositorioAutenticacaoApi(Context contexto) {
        executor = new ExecutorHttp(contexto, TradutorErrosApi::traduzir);
        executorRenovacao = new ExecutorHttp(contexto, RepositorioAutenticacaoApi::traduzirFalhaDeRenovacao);
        // Requisições em nome do usuário logado: renovam o token sozinhas (RenovadorSessao).
        executorSessao = new ExecutorHttp(contexto, TradutorErrosApi::traduzir, RenovadorSessao.global(contexto));
    }

    /**
     * Na renovação, 401/403 significa que a sessão acabou (refresh token revogado ou vencido).
     * Conta bloqueada mantém a mensagem da moderação; as outras falhas (rede, 429, 5xx) seguem
     * como passageiras, sem código, e não encerram a sessão.
     */
    static FalhaHttp traduzirFalhaDeRenovacao(int codigoHttp, String corpo) {
        FalhaHttp falha = TradutorErrosApi.traduzir(codigoHttp, corpo);
        if (codigoHttp != 401 && codigoHttp != 403) {
            return falha;
        }
        if (CodigosErro.CONTA_BLOQUEADA.equals(falha.getCodigoErro())) {
            return falha;
        }
        return new FalhaHttp(MensagensErro.SESSAO_EXPIRADA, null, codigoHttp, CodigosErro.SESSAO_EXPIRADA);
    }

    /** POST /api/auth/login { email, senha, confirmarReativacao? } */
    @Override
    public void entrar(String email, String senha, boolean confirmarReativacao, RetornoRepositorio<ResultadoLogin> retorno) {
        executar(executor, post("auth/login", corpoLogin(email, senha, confirmarReativacao)), retorno,
                RepositorioAutenticacaoApi::lerResultadoLogin);
    }

    static JsonObject corpoLogin(String email, String senha, boolean confirmarReativacao) {
        JsonObject corpo = new JsonObject();
        corpo.addProperty("email", email.trim());
        corpo.addProperty("senha", senha);
        if (confirmarReativacao) {
            corpo.addProperty("confirmarReativacao", true);
        }
        return corpo;
    }

    /**
     * POST /api/auth/register/candidato { nome, email, senha, telefone, cpf, pais, dataNascimento,
     * cidade, estado }. A API exige todos (autenticacaoValidator.validarCadastroCandidato).
     */
    @Override
    public void cadastrarPessoa(DadosCadastroPessoa dados, RetornoRepositorio<ResultadoCadastro> retorno) {
        executar(executor, post("auth/register/candidato", corpoCadastroPessoa(dados)), retorno,
                RepositorioAutenticacaoApi::lerResultadoCadastro);
    }

    static JsonObject corpoCadastroPessoa(DadosCadastroPessoa dados) {
        JsonObject corpo = new JsonObject();
        corpo.addProperty("nome", dados.nome);
        corpo.addProperty("email", dados.email);
        corpo.addProperty("senha", dados.senha);
        corpo.addProperty("telefone", dados.telefone);
        corpo.addProperty("cpf", dados.cpf);
        corpo.addProperty("pais", DadosCadastroPessoa.PAIS_PADRAO);
        corpo.addProperty("dataNascimento", dados.dataNascimentoIso);
        corpo.addProperty("cidade", dados.cidade);
        corpo.addProperty("estado", dados.estado);
        // A API recusa o cadastro sem a versão dos documentos legais que a pessoa aceitou.
        corpo.addProperty("termosVersao", dados.termosVersao);
        return corpo;
    }

    @Override
    public boolean empresaExigeContaDePessoa() {
        return true;
    }

    /**
     * POST /api/auth/register/empresa (campos de autenticacaoValidator.validarCadastroEmpresa), em nome da
     * conta de candidato logada: a API recusa sem sessão de candidato (401) e tira o vínculo do token,
     * nunca do corpo. Por isso vai com o token e renova a sessão sozinha se ela tiver vencido.
     */
    @Override
    public void cadastrarEmpresa(DadosCadastroEmpresa dados, RetornoRepositorio<ResultadoCadastro> retorno) {
        if (!ClienteApi.estaConfigurada()) {
            executorSessao.falhar(retorno, new FalhaHttp("O endereço da API ainda não foi configurado (URL_API). Veja o README."));
            return;
        }
        JsonObject corpo = corpoCadastroEmpresa(dados);
        executorSessao.executarComSessao(
                token -> ClienteApi.requisicaoAutenticada("auth/register/empresa", token)
                        .post(RequestBody.create(corpo.toString(), ClienteHttp.TIPO_JSON))
                        .build(),
                retorno,
                RepositorioAutenticacaoApi::lerResultadoCadastro);
    }

    static JsonObject corpoCadastroEmpresa(DadosCadastroEmpresa dados) {
        JsonObject corpo = new JsonObject();
        corpo.addProperty("nome", dados.nome);
        corpo.addProperty("email", dados.email);
        corpo.addProperty("senha", dados.senha);
        corpo.addProperty("cnpj", dados.cnpj);
        corpo.addProperty("razaoSocial", dados.razaoSocial);
        adicionarSePreenchido(corpo, "telefone", dados.telefone);
        adicionarSePreenchido(corpo, "nomeFantasia", dados.nomeFantasia);
        adicionarSePreenchido(corpo, "setor", dados.setor);
        adicionarSePreenchido(corpo, "porte", dados.porte);
        adicionarSePreenchido(corpo, "site", dados.site);
        adicionarSePreenchido(corpo, "descricao", dados.descricao);
        adicionarSePreenchido(corpo, "cidade", dados.cidade);
        adicionarSePreenchido(corpo, "estado", dados.estado);
        adicionarSePreenchido(corpo, "endereco", dados.endereco);
        adicionarSePreenchido(corpo, "cep", dados.cep);
        // A API recusa o cadastro sem a versão dos documentos legais que a pessoa aceitou.
        corpo.addProperty("termosVersao", dados.termosVersao);
        return corpo;
    }

    /**
     * POST /api/auth/refresh { refreshToken }. A resposta não traz a empresa
     * (só o login e o cadastro trazem), então o status da empresa é mantido.
     */
    @Override
    public void renovarSessao(SessaoUsuario sessao, RetornoRepositorio<SessaoUsuario> retorno) {
        JsonObject corpo = new JsonObject();
        corpo.addProperty("refreshToken", sessao.getTokenRenovacao());
        executar(executorRenovacao, post("auth/refresh", corpo), retorno,
                json -> lerSessao(json, sessao.getStatusEmpresa()));
    }

    /**
     * GET /api/auth/me, com renovação automática do token. Só a situação da empresa interessa
     * (POST /auth/refresh não a devolve): devolve statusAprovacao, ou null se a conta não tiver empresa.
     */
    @Override
    public void carregarStatusEmpresa(SessaoUsuario sessao, RetornoRepositorio<String> retorno) {
        if (!ClienteApi.estaConfigurada()) {
            executorSessao.falhar(retorno, new FalhaHttp("O endereço da API ainda não foi configurado (URL_API). Veja o README."));
            return;
        }
        executorSessao.executarComSessao(
                token -> ClienteApi.requisicaoAutenticada("auth/me", token).get().build(),
                retorno,
                RepositorioAutenticacaoApi::lerStatusEmpresa);
    }

    @Override
    public boolean confirmaEmailPorCodigo() {
        return true;
    }

    /** POST /api/auth/cadastro/confirmar-email { email, codigo }. Não devolve sessão: depois é só entrar. */
    @Override
    public void confirmarEmail(String email, String codigo, RetornoRepositorio<Void> retorno) {
        executar(executor, post("auth/cadastro/confirmar-email", corpoConfirmacaoEmail(email, codigo)), retorno,
                json -> null);
    }

    /** POST /api/auth/cadastro/reenviar-confirmacao { email }. Espera de 60 s entre envios, no servidor. */
    @Override
    public void reenviarCodigoEmail(String email, RetornoRepositorio<Void> retorno) {
        JsonObject corpo = new JsonObject();
        corpo.addProperty("email", email.trim().toLowerCase(Locale.ROOT));
        executar(executor, post("auth/cadastro/reenviar-confirmacao", corpo), retorno, json -> null);
    }

    static JsonObject corpoConfirmacaoEmail(String email, String codigo) {
        JsonObject corpo = new JsonObject();
        corpo.addProperty("email", email.trim().toLowerCase(Locale.ROOT));
        corpo.addProperty("codigo", codigo.trim());
        return corpo;
    }

    /**
     * POST /api/auth/senha/esqueci { email }. A API manda um e-mail com código e link
     * para a página de redefinição do site (a resposta é sempre genérica).
     */
    @Override
    public void enviarLinkNovaSenha(String email, RetornoRepositorio<Void> retorno) {
        JsonObject corpo = new JsonObject();
        corpo.addProperty("email", email.trim());
        executar(executor, post("auth/senha/esqueci", corpo), retorno, json -> null);
    }

    /** POST /api/auth/senha/redefinir { token, novaSenha } */
    @Override
    public void alterarSenha(String tokenRecuperacao, String novaSenha, RetornoRepositorio<Void> retorno) {
        JsonObject corpo = new JsonObject();
        corpo.addProperty("token", tokenRecuperacao);
        corpo.addProperty("novaSenha", novaSenha);
        executar(executor, post("auth/senha/redefinir", corpo), retorno, json -> null);
    }

    /** POST /api/auth/logout { refreshToken }, com o token de acesso no cabeçalho. */
    @Override
    public void sair(SessaoUsuario sessao) {
        if (!ClienteApi.estaConfigurada()) {
            return;
        }
        JsonObject corpo = new JsonObject();
        corpo.addProperty("refreshToken", sessao.getTokenRenovacao());
        executor.enviarSemResposta(ClienteApi.requisicaoAutenticada("auth/logout", sessao.getTokenAcesso())
                .post(RequestBody.create(corpo.toString(), ClienteHttp.TIPO_JSON))
                .build());
    }

    // ---------------------------------------------------------------------
    // Leitura das respostas (estáticos e sem Android, para os testes JUnit)

    /** { usuario, token, refreshToken } | { emailNaoVerificado, email } | { contaPausada } */
    static ResultadoLogin lerResultadoLogin(JsonObject json) {
        if (verdadeiro(json, "emailNaoVerificado")) {
            return ResultadoLogin.emailNaoConfirmado(texto(json, "email"));
        }
        if (verdadeiro(json, "contaPausada")) {
            return ResultadoLogin.contaPausada();
        }
        return ResultadoLogin.autenticado(lerSessao(json, null));
    }

    /** { usuario, token, refreshToken } | { pendenteVerificacaoEmail, email } */
    static ResultadoCadastro lerResultadoCadastro(JsonObject json) {
        if (verdadeiro(json, "pendenteVerificacaoEmail")) {
            return ResultadoCadastro.pendenteDeConfirmacao(texto(json, "email"));
        }
        return new ResultadoCadastro(lerSessao(json, null));
    }

    /** { usuario: { empresa: { statusAprovacao } } } de GET /auth/me. */
    static String lerStatusEmpresa(JsonObject json) {
        if (!json.has("usuario") || !json.get("usuario").isJsonObject()) {
            return null;
        }
        JsonObject usuario = json.getAsJsonObject("usuario");
        if (!usuario.has("empresa") || !usuario.get("empresa").isJsonObject()) {
            return null;
        }
        return texto(usuario.getAsJsonObject("empresa"), "statusAprovacao");
    }

    static SessaoUsuario lerSessao(JsonObject json, String statusEmpresaAnterior) {
        JsonObject usuario = json.getAsJsonObject("usuario");
        TipoConta tipo = TipoConta.doCodigo(texto(usuario, "tipoUsuario"));
        if (tipo == null) {
            throw new ExecutorHttp.ErroAmigavel(TIPO_NAO_SUPORTADO);
        }

        String statusEmpresa = statusEmpresaAnterior;
        if (usuario.has("empresa") && usuario.get("empresa").isJsonObject()) {
            statusEmpresa = texto(usuario.getAsJsonObject("empresa"), "statusAprovacao");
        }

        String token = texto(json, "token");
        return new SessaoUsuario(
                texto(usuario, "id"),
                texto(usuario, "email"),
                texto(usuario, "nome"),
                tipo,
                statusEmpresa,
                token,
                texto(json, "refreshToken"),
                lerExpiracaoJwt(token, System.currentTimeMillis()),
                ORIGEM);
    }

    /**
     * Lê o "exp" (segundos) do JWT. Só para saber quando renovar: quem confere a
     * assinatura do token é a API, nunca o app.
     */
    static long lerExpiracaoJwt(String token, long agoraMillis) {
        try {
            String[] partes = token.split("\\.");
            String carga = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
            return JsonParser.parseString(carga).getAsJsonObject().get("exp").getAsLong() * 1000;
        } catch (RuntimeException formatoInesperado) {
            return agoraMillis + VALIDADE_PADRAO_MILLIS;
        }
    }

    // ---------------------------------------------------------------------

    /** Montada só em executar(), depois de conferir URL_API (vazia, faria o OkHttp lançar exceção). */
    private static Supplier<Request> post(String caminho, JsonObject corpo) {
        return () -> ClienteApi.requisicao(caminho)
                .post(RequestBody.create(corpo.toString(), ClienteHttp.TIPO_JSON))
                .build();
    }

    private static <T> void executar(ExecutorHttp executor, Supplier<Request> requisicao, RetornoRepositorio<T> retorno,
                                     ExecutorHttp.LeitorResposta<T> leitor) {
        if (!ClienteApi.estaConfigurada()) {
            executor.falhar(retorno, new FalhaHttp("O endereço da API ainda não foi configurado (URL_API). Veja o README."));
            return;
        }
        executor.executar(requisicao.get(), retorno, leitor);
    }

    private static void adicionarSePreenchido(JsonObject corpo, String campo, String valor) {
        if (valor != null && !valor.isEmpty()) {
            corpo.addProperty(campo, valor);
        }
    }

    private static boolean verdadeiro(JsonObject json, String chave) {
        return json.has(chave) && json.get(chave).isJsonPrimitive() && json.get(chave).getAsBoolean();
    }

    private static String texto(JsonObject json, String chave) {
        return json.has(chave) && json.get(chave).isJsonPrimitive() ? json.get(chave).getAsString() : null;
    }
}
