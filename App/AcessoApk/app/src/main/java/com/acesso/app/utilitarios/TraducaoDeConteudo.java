package com.acesso.app.utilitarios;

import android.view.View;
import android.widget.TextView;

import com.acesso.app.R;
import com.acesso.app.modelos.Mencao;
import com.acesso.app.modelos.SessaoUsuario;
import com.acesso.app.repositorios.RepositorioConteudo;
import com.acesso.app.repositorios.RetornoRepositorio;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * "Traduzir" nas publicações e comentários, como no Site: o texto escrito por outras pessoas vem em português e,
 * quando o app está em outro idioma, um toque o traduz pelo servidor (POST /traducoes); outro toque volta ao
 * original. Só conteúdo público passa por aqui (publicação e comentário; nunca mensagem privada).
 */
public final class TraducaoDeConteudo {

    /** Traduções já feitas nesta sessão do app, por idioma e texto: voltar a traduzir o mesmo texto não vai à rede. */
    private static final Map<String, String> CACHE = new HashMap<>();

    private TraducaoDeConteudo() {
    }

    /** O botão só faz sentido quando o app não está em português e há texto. */
    public static boolean disponivel(String texto) {
        return !"pt".equals(Frases.idioma()) && texto != null && !texto.trim().isEmpty();
    }

    /**
     * Liga {@code botao} ao {@code texto}: mostra o botão se houver o que traduzir e alterna entre o original (com
     * os links de marcações e hashtags) e a tradução.
     */
    public static void ligar(android.widget.Button botao, TextView texto, String original, List<Mencao> mencoes,
                             RepositorioConteudo repositorio, SessaoUsuario sessao) {
        if (!disponivel(original)) {
            botao.setVisibility(View.GONE);
            return;
        }
        botao.setVisibility(View.VISIBLE);
        botao.setText(R.string.traduzir_botao);
        boolean[] traduzido = {false};
        botao.setOnClickListener(v -> {
            if (traduzido[0]) {
                TextoComLinks.aplicar(texto, original, mencoes);
                botao.setText(R.string.traduzir_botao);
                traduzido[0] = false;
                return;
            }
            String destino = Frases.idioma();
            String guardada = CACHE.get(destino + "|" + original);
            if (guardada != null) {
                mostrarTraduzido(botao, texto, guardada);
                traduzido[0] = true;
                return;
            }
            botao.setEnabled(false);
            botao.setText(R.string.traduzir_carregando);
            repositorio.traduzir(sessao, Collections.singletonList(original), "pt", destino,
                    new RetornoRepositorio<List<String>>() {
                        @Override
                        public void aoConcluir(List<String> resultado) {
                            botao.setEnabled(true);
                            if (resultado == null || resultado.isEmpty() || resultado.get(0) == null) {
                                botao.setText(R.string.traduzir_botao);
                                return;
                            }
                            CACHE.put(destino + "|" + original, resultado.get(0));
                            mostrarTraduzido(botao, texto, resultado.get(0));
                            traduzido[0] = true;
                        }

                        @Override
                        public void aoFalhar(String mensagem) {
                            botao.setEnabled(true);
                            botao.setText(R.string.traduzir_botao);
                            android.widget.Toast.makeText(botao.getContext(),
                                    R.string.traduzir_erro, android.widget.Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    private static void mostrarTraduzido(android.widget.Button botao, TextView texto, String traduzido) {
        // Traduzido, o nome marcado pode ter mudado: só as hashtags continuam links.
        TextoComLinks.aplicar(texto, traduzido, null);
        botao.setText(R.string.traduzir_original);
    }
}
