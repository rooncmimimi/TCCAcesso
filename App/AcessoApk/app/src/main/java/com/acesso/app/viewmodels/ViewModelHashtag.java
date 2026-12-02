package com.acesso.app.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.acesso.app.modelos.Publicacao;
import com.acesso.app.repositorios.FabricaRepositorios;
import com.acesso.app.repositorios.RepositorioConteudo;
import com.acesso.app.repositorios.RetornoRepositorio;
import com.acesso.app.utilitarios.GerenciadorSessao;

import java.util.List;

/** As publicações que usam uma hashtag (como a página /hashtag/:tag do site). */
public class ViewModelHashtag extends AndroidViewModel {

    private final RepositorioConteudo repositorio;
    private final GerenciadorSessao gerenciadorSessao;
    private final MutableLiveData<EstadoConteudo<List<Publicacao>>> publicacoes = new MutableLiveData<>();
    private String tag;

    public ViewModelHashtag(@NonNull Application aplicacao) {
        super(aplicacao);
        gerenciadorSessao = new GerenciadorSessao(aplicacao);
        repositorio = FabricaRepositorios.conteudo(aplicacao);
    }

    public LiveData<EstadoConteudo<List<Publicacao>>> getPublicacoes() {
        return publicacoes;
    }

    public void carregar(String novaTag) {
        if (novaTag.equals(tag) && publicacoes.getValue() != null && publicacoes.getValue().dados != null) {
            return;
        }
        tag = novaTag;
        recarregar();
    }

    public void recarregar() {
        if (tag == null) {
            return;
        }
        publicacoes.setValue(EstadoConteudo.carregando());
        repositorio.listarPublicacoesDaHashtag(gerenciadorSessao.obter(), tag, new RetornoRepositorio<List<Publicacao>>() {
            @Override
            public void aoConcluir(List<Publicacao> resultado) {
                publicacoes.setValue(EstadoConteudo.pronto(resultado));
            }

            @Override
            public void aoFalhar(String mensagem) {
                publicacoes.setValue(EstadoConteudo.comMensagem(mensagem));
            }
        });
    }
}
