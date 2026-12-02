package com.acesso.app.telas;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.lifecycle.ViewModelProvider;

import com.acesso.app.R;
import com.acesso.app.databinding.ItemPublicacaoBinding;
import com.acesso.app.databinding.TelaHashtagBinding;
import com.acesso.app.modelos.Publicacao;
import com.acesso.app.modelos.TipoConta;
import com.acesso.app.utilitarios.ExibidorEstado;
import com.acesso.app.utilitarios.ExibidorImagens;
import com.acesso.app.utilitarios.ExibidorImagem;
import com.acesso.app.utilitarios.MargensSistema;
import com.acesso.app.utilitarios.Rotulos;
import com.acesso.app.repositorios.FabricaRepositorios;
import com.acesso.app.utilitarios.GerenciadorSessao;
import com.acesso.app.utilitarios.TextoComLinks;
import com.acesso.app.utilitarios.TraducaoDeConteudo;
import com.acesso.app.viewmodels.ViewModelHashtag;

import java.util.List;

/**
 * Publicações com uma hashtag, aberta pelo toque em "#tag". Só leitura: autor (abre o perfil), texto com os
 * mesmos links, imagens e a contagem; curtir e comentar ficam no feed.
 */
public class TelaHashtag extends TelaAutenticada {

    private static final String EXTRA_TAG = "tag";

    private TelaHashtagBinding componentes;
    private ViewModelHashtag viewModel;

    public static void abrir(Context contexto, String tag) {
        if (tag == null || tag.isEmpty()) {
            return;
        }
        contexto.startActivity(new Intent(contexto, TelaHashtag.class).putExtra(EXTRA_TAG, tag));
    }

    @Override
    protected void onCreate(Bundle estadoSalvo) {
        super.onCreate(estadoSalvo);
        String tag = getIntent().getStringExtra(EXTRA_TAG);
        if (!sessaoValida() || tag == null) {
            finish();
            return;
        }
        componentes = TelaHashtagBinding.inflate(getLayoutInflater());
        setContentView(componentes.getRoot());
        MargensSistema.aplicar(this, componentes.getRoot());
        componentes.barraSuperior.setNavigationOnClickListener(v -> finish());
        componentes.tituloHashtag.setText("#" + tag);
        setTitle("#" + tag);

        viewModel = new ViewModelProvider(this).get(ViewModelHashtag.class);
        viewModel.getPublicacoes().observe(this, estado -> {
            componentes.listaPublicacoes.removeAllViews();
            boolean vazio = estado != null && estado.dados != null && estado.dados.isEmpty();
            if (ExibidorEstado.mostrar(componentes.estado, estado, vazio,
                    getString(R.string.hashtag_sem_publicacoes), viewModel::recarregar)) {
                mostrar(estado.dados);
            }
        });
        viewModel.carregar(tag);
    }

    private void mostrar(List<Publicacao> publicacoes) {
        float densidade = getResources().getDisplayMetrics().density;
        for (Publicacao publicacao : publicacoes) {
            ItemPublicacaoBinding item = ItemPublicacaoBinding.inflate(getLayoutInflater(), componentes.listaPublicacoes, false);
            String tipo = getString(publicacao.tipoAutor == TipoConta.EMPRESA
                    ? R.string.tipo_conta_empresa : R.string.tipo_conta_pessoa);
            item.textoIniciais.setText(Rotulos.iniciais(publicacao.nomeAutor));
            ExibidorImagem.avatar(item.imagemAvatar, publicacao.fotoAutorUrl, (int) (densidade * 48));
            item.textoAutor.setText(publicacao.nomeAutor);
            item.textoDetalhes.setText(tipo + " · " + publicacao.quando);
            boolean temTexto = publicacao.conteudo != null && !publicacao.conteudo.trim().isEmpty();
            item.textoConteudo.setVisibility(temTexto ? View.VISIBLE : View.GONE);
            if (temTexto) {
                TextoComLinks.aplicar(item.textoConteudo, publicacao.conteudo, publicacao.mencoes);
            }
            item.textoInteracoes.setText(getString(R.string.publicacao_contagem, publicacao.curtidas, publicacao.comentarios));
            TraducaoDeConteudo.ligar(item.botaoTraduzir, item.textoConteudo, publicacao.conteudo, publicacao.mencoes,
                    FabricaRepositorios.conteudo(this), new GerenciadorSessao(this).obter());
            ExibidorImagens.mostrar(this, item.listaImagens, publicacao.anexos);
            if (publicacao.autorId != null) {
                item.linhaAutor.setOnClickListener(v -> TelaPerfilUsuario.abrir(this, publicacao.autorId));
            } else {
                item.linhaAutor.setBackground(null);
            }
            item.botaoMais.setVisibility(View.GONE);
            item.botaoCurtir.setVisibility(View.GONE);
            item.botaoComentar.setVisibility(View.GONE);
            item.botaoCompartilhar.setVisibility(View.GONE);
            componentes.listaPublicacoes.addView(item.getRoot());
        }
    }
}
