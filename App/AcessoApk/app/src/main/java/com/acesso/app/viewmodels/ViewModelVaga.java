package com.acesso.app.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.acesso.app.modelos.Candidatura;
import com.acesso.app.modelos.EscolhaDeCompartilhamento;
import com.acesso.app.modelos.OpcoesDeCompartilhamento;
import com.acesso.app.modelos.PreviaDaCandidatura;
import com.acesso.app.modelos.SessaoUsuario;
import com.acesso.app.modelos.Vaga;
import com.acesso.app.repositorios.FabricaRepositorios;
import com.acesso.app.repositorios.RepositorioConteudo;
import com.acesso.app.repositorios.RetornoRepositorio;
import com.acesso.app.utilitarios.GerenciadorSessao;

import java.util.List;

/** Detalhe da vaga (página /vaga/:id do site) e a candidatura da pessoa logada. */
public class ViewModelVaga extends AndroidViewModel {

    /** Situação do botão "Candidatar-se". */
    public enum SituacaoCandidatura { DISPONIVEL, ENVIANDO, ENVIADA }

    private final RepositorioConteudo repositorio;
    private final GerenciadorSessao gerenciadorSessao;
    private final MutableLiveData<EstadoConteudo<Vaga>> vaga = new MutableLiveData<>();
    private final MutableLiveData<SituacaoCandidatura> candidatura = new MutableLiveData<>(SituacaoCandidatura.DISPONIVEL);
    /** Resultado da candidatura para a mensagem de status: sucesso ou o erro da API. */
    private final MutableLiveData<EstadoConteudo<String>> resultadoCandidatura = new MutableLiveData<>();
    private final MutableLiveData<EstadoConteudo<OpcoesDeCompartilhamento>> opcoes = new MutableLiveData<>();
    private final MutableLiveData<EstadoConteudo<PreviaDaCandidatura>> previa = new MutableLiveData<>();
    private String vagaId;

    public ViewModelVaga(@NonNull Application aplicacao) {
        super(aplicacao);
        gerenciadorSessao = new GerenciadorSessao(aplicacao);
        repositorio = FabricaRepositorios.conteudo(aplicacao);
    }

    public LiveData<EstadoConteudo<Vaga>> getVaga() {
        return vaga;
    }

    public LiveData<SituacaoCandidatura> getCandidatura() {
        return candidatura;
    }

    public LiveData<EstadoConteudo<String>> getResultadoCandidatura() {
        return resultadoCandidatura;
    }

    public void carregar(String id) {
        if (id.equals(vagaId) && vaga.getValue() != null && vaga.getValue().dados != null) {
            return;
        }
        vagaId = id;
        vaga.setValue(EstadoConteudo.carregando());
        repositorio.obterVaga(gerenciadorSessao.obter(), id, new RetornoRepositorio<Vaga>() {
            @Override
            public void aoConcluir(Vaga resultado) {
                vaga.setValue(EstadoConteudo.pronto(resultado));
            }

            @Override
            public void aoFalhar(String mensagem) {
                vaga.setValue(EstadoConteudo.comMensagem(mensagem));
            }
        });
        conferirCandidaturaExistente(id);
    }

    /**
     * Pessoa que já se candidatou vê "Candidatura enviada" em vez do botão (a API recusaria a repetida
     * com 409). Se a consulta falhar, o botão fica disponível e a própria API avisa no envio.
     */
    private void conferirCandidaturaExistente(String id) {
        SessaoUsuario sessao = gerenciadorSessao.obter();
        if (sessao == null || sessao.ehEmpresa()) {
            return;
        }
        repositorio.listarCandidaturas(sessao, new RetornoRepositorio<List<Candidatura>>() {
            @Override
            public void aoConcluir(List<Candidatura> candidaturas) {
                for (Candidatura existente : candidaturas) {
                    if (id.equals(existente.vagaId) && !"cancelada".equals(existente.status)) {
                        candidatura.setValue(SituacaoCandidatura.ENVIADA);
                        return;
                    }
                }
            }

            @Override
            public void aoFalhar(String mensagem) {
                // O botão continua disponível.
            }
        });
    }

    public void recarregar() {
        String id = vagaId;
        vagaId = null;
        if (id != null) {
            carregar(id);
        }
    }

    public LiveData<EstadoConteudo<OpcoesDeCompartilhamento>> getOpcoes() {
        return opcoes;
    }

    public LiveData<EstadoConteudo<PreviaDaCandidatura>> getPrevia() {
        return previa;
    }

    /** O que a pessoa registrou em "Minha acessibilidade" e pode escolher compartilhar. Carrega uma vez por tela. */
    public void carregarOpcoes() {
        EstadoConteudo<OpcoesDeCompartilhamento> atual = opcoes.getValue();
        if (atual != null && (atual.carregando || atual.dados != null)) {
            return;
        }
        opcoes.setValue(EstadoConteudo.carregando());
        repositorio.obterOpcoesDeCompartilhamento(gerenciadorSessao.obter(), new RetornoRepositorio<OpcoesDeCompartilhamento>() {
            @Override
            public void aoConcluir(OpcoesDeCompartilhamento resultado) {
                opcoes.setValue(EstadoConteudo.pronto(resultado));
            }

            @Override
            public void aoFalhar(String mensagem) {
                opcoes.setValue(EstadoConteudo.comMensagem(mensagem));
            }
        });
    }

    /** Pede ao servidor o que a empresa receberia com esta escolha. Não envia nada. */
    public void pedirPrevia(EscolhaDeCompartilhamento escolha) {
        if (vagaId == null) {
            return;
        }
        previa.setValue(EstadoConteudo.carregando());
        repositorio.previaDaCandidatura(gerenciadorSessao.obter(), vagaId, escolha, new RetornoRepositorio<PreviaDaCandidatura>() {
            @Override
            public void aoConcluir(PreviaDaCandidatura resultado) {
                previa.setValue(EstadoConteudo.pronto(resultado));
            }

            @Override
            public void aoFalhar(String mensagem) {
                previa.setValue(EstadoConteudo.comMensagem(mensagem));
            }
        });
    }

    /** {@code mensagem} é opcional (apresentação para a empresa, até 2000 caracteres). */
    public void candidatar(String mensagem, String textoSucesso) {
        candidatar(mensagem, null, false, textoSucesso);
    }

    /**
     * Candidatura com as escolhas de compartilhamento. {@code aceita} é a confirmação da autorização, dada depois
     * de ver a prévia; só vale (e só é enviada) se a escolha leva algo.
     */
    public void candidatar(String mensagem, EscolhaDeCompartilhamento escolha, boolean aceita, String textoSucesso) {
        if (vagaId == null || candidatura.getValue() != SituacaoCandidatura.DISPONIVEL) {
            return;
        }
        candidatura.setValue(SituacaoCandidatura.ENVIANDO);
        resultadoCandidatura.setValue(null);
        repositorio.candidatar(gerenciadorSessao.obter(), vagaId, mensagem, escolha, aceita, new RetornoRepositorio<Void>() {
            @Override
            public void aoConcluir(Void resultado) {
                candidatura.setValue(SituacaoCandidatura.ENVIADA);
                resultadoCandidatura.setValue(EstadoConteudo.pronto(textoSucesso));
            }

            @Override
            public void aoFalhar(String mensagem) {
                candidatura.setValue(SituacaoCandidatura.DISPONIVEL);
                resultadoCandidatura.setValue(EstadoConteudo.comMensagem(mensagem));
            }
        });
    }
}
