package com.acesso.app.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.acesso.app.modelos.ItemLinhaDoTempo;
import com.acesso.app.repositorios.FabricaRepositorios;
import com.acesso.app.repositorios.RepositorioConteudo;
import com.acesso.app.repositorios.RetornoRepositorio;
import com.acesso.app.utilitarios.GerenciadorSessao;

import java.util.List;

/** As publicações e os compartilhamentos do próprio perfil (a linha do tempo da aba Perfil). */
public class ViewModelLinhaDoTempo extends AndroidViewModel {

    private final RepositorioConteudo repositorio;
    private final GerenciadorSessao gerenciadorSessao;
    private final MutableLiveData<EstadoConteudo<List<ItemLinhaDoTempo>>> itens = new MutableLiveData<>();

    public ViewModelLinhaDoTempo(@NonNull Application aplicacao) {
        super(aplicacao);
        gerenciadorSessao = new GerenciadorSessao(aplicacao);
        repositorio = FabricaRepositorios.conteudo(aplicacao);
    }

    public LiveData<EstadoConteudo<List<ItemLinhaDoTempo>>> getItens() {
        return itens;
    }

    /** Busca de novo; a lista que já está na tela fica até a resposta chegar (sem piscar a cada volta à aba). */
    public void carregar() {
        com.acesso.app.modelos.SessaoUsuario sessao = gerenciadorSessao.obter();
        if (sessao != null) {
            carregar(sessao.getIdUsuario());
        }
    }

    /** A linha do tempo de qualquer perfil (a do próprio ou a de outra pessoa ou empresa). */
    public void carregar(String usuarioId) {
        com.acesso.app.modelos.SessaoUsuario sessao = gerenciadorSessao.obter();
        if (sessao == null || usuarioId == null) {
            return;
        }
        EstadoConteudo<List<ItemLinhaDoTempo>> atual = itens.getValue();
        if (atual == null || atual.dados == null) {
            itens.setValue(EstadoConteudo.carregando());
        }
        repositorio.linhaDoTempo(sessao, usuarioId, new RetornoRepositorio<List<ItemLinhaDoTempo>>() {
            @Override
            public void aoConcluir(List<ItemLinhaDoTempo> resultado) {
                itens.setValue(EstadoConteudo.pronto(resultado));
            }

            @Override
            public void aoFalhar(String mensagem) {
                EstadoConteudo<List<ItemLinhaDoTempo>> anterior = itens.getValue();
                // Se já havia uma lista, mantém; só mostra o erro quando não há nada para mostrar.
                if (anterior == null || anterior.dados == null) {
                    itens.setValue(EstadoConteudo.comMensagem(mensagem));
                }
            }
        });
    }
}
