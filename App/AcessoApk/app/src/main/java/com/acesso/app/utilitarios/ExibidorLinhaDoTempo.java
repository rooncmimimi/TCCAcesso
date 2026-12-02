package com.acesso.app.utilitarios;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import com.acesso.app.R;
import com.acesso.app.databinding.ItemPublicacaoBinding;
import com.acesso.app.modelos.ItemLinhaDoTempo;
import com.acesso.app.modelos.Publicacao;
import com.acesso.app.modelos.SessaoUsuario;
import com.acesso.app.modelos.TipoConta;
import com.acesso.app.repositorios.FabricaRepositorios;
import com.acesso.app.repositorios.RepositorioConteudo;
import com.acesso.app.telas.TelaPerfilUsuario;

import java.util.List;

/**
 * A linha do tempo de um perfil: cada publicação da pessoa e cada publicação que ela compartilhou, intercaladas por
 * data (como a linha do tempo do perfil no site). Só leitura: autor (abre o perfil), texto com os links de
 * marcações e hashtags, imagens e a contagem, e o botão Compartilhar; curtir e comentar ficam no feed.
 */
public final class ExibidorLinhaDoTempo {

    private ExibidorLinhaDoTempo() {
    }

    /**
     * @param nomeDono       nome da pessoa dona do perfil, quando não é a própria conta ("Fulano compartilhou · …");
     *                       null no perfil de quem está logado ("Você compartilhou · …")
     * @param aoCompartilhar roda depois de compartilhar uma publicação daqui (o perfil próprio recarrega a lista)
     */
    public static void mostrar(Context contexto, LayoutInflater inflador, LinearLayout lista, List<ItemLinhaDoTempo> itens,
                               String nomeDono, Runnable aoCompartilhar) {
        lista.removeAllViews();
        float densidade = contexto.getResources().getDisplayMetrics().density;
        RepositorioConteudo repositorio = FabricaRepositorios.conteudo(contexto);
        SessaoUsuario sessao = new GerenciadorSessao(contexto).obter();
        for (ItemLinhaDoTempo item : itens) {
            Publicacao publicacao = item.publicacao;
            ItemPublicacaoBinding vista = ItemPublicacaoBinding.inflate(inflador, lista, false);

            if (item.compartilhamento) {
                String linha = nomeDono == null
                        ? contexto.getString(R.string.perfil_compartilhou, item.quando)
                        : contexto.getString(R.string.perfil_compartilhou_outro, nomeDono, item.quando);
                if (item.comentario != null && !item.comentario.trim().isEmpty()) {
                    linha += "\n" + item.comentario.trim();
                }
                vista.textoCompartilhamento.setText(linha);
                vista.textoCompartilhamento.setVisibility(View.VISIBLE);
            }

            String tipo = contexto.getString(publicacao.tipoAutor == TipoConta.EMPRESA
                    ? R.string.tipo_conta_empresa : R.string.tipo_conta_pessoa);
            vista.textoIniciais.setText(Rotulos.iniciais(publicacao.nomeAutor));
            ExibidorImagem.avatar(vista.imagemAvatar, publicacao.fotoAutorUrl, (int) (densidade * 48));
            vista.textoAutor.setText(publicacao.nomeAutor);
            vista.textoDetalhes.setText(tipo + " · " + publicacao.quando);
            boolean temTexto = publicacao.conteudo != null && !publicacao.conteudo.trim().isEmpty();
            vista.textoConteudo.setVisibility(temTexto ? View.VISIBLE : View.GONE);
            if (temTexto) {
                TextoComLinks.aplicar(vista.textoConteudo, publicacao.conteudo, publicacao.mencoes);
            }
            vista.textoInteracoes.setText(contexto.getString(R.string.publicacao_contagem,
                    publicacao.curtidas, publicacao.comentarios));
            TraducaoDeConteudo.ligar(vista.botaoTraduzir, vista.textoConteudo, publicacao.conteudo, publicacao.mencoes,
                    repositorio, sessao);
            ExibidorImagens.mostrar(contexto, vista.listaImagens, publicacao.anexos);
            if (publicacao.autorId != null) {
                vista.linhaAutor.setOnClickListener(v -> TelaPerfilUsuario.abrir(contexto, publicacao.autorId));
            } else {
                vista.linhaAutor.setBackground(null);
            }
            vista.botaoMais.setVisibility(View.GONE);
            vista.botaoCurtir.setVisibility(View.GONE);
            vista.botaoComentar.setVisibility(View.GONE);
            vista.botaoCompartilhar.setOnClickListener(v ->
                    DialogoCompartilhar.mostrar(contexto, publicacao.id, aoCompartilhar));
            lista.addView(vista.getRoot());
        }
    }
}
