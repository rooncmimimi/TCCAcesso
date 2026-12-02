package com.acesso.app.utilitarios;

import android.content.Context;

import com.acesso.app.R;
import com.acesso.app.modelos.PreviaDaCandidatura;

import java.util.ArrayList;
import java.util.List;

/** Texto da prévia "o que a empresa vai receber", montado a partir do que o servidor devolveu. */
public final class TextoDaPrevia {

    private TextoDaPrevia() {
    }

    public static String montar(Context contexto, PreviaDaCandidatura previa) {
        StringBuilder texto = new StringBuilder();
        texto.append(contexto.getString(R.string.cand_previa_cabecalho,
                vazioSeNulo(previa.empresa), vazioSeNulo(previa.tituloDaVaga)));
        linha(texto, contexto.getString(R.string.cand_previa_profissional));

        boolean algo = false;
        if (!previa.adaptacoes.isEmpty()) {
            List<String> nomes = new ArrayList<>();
            for (String chave : previa.adaptacoes) {
                int recurso = Rotulos.adaptacao(chave);
                nomes.add(recurso != 0 ? contexto.getString(recurso) : chave);
            }
            linha(texto, contexto.getString(R.string.cand_previa_adaptacoes, String.join(", ", nomes)));
            algo = true;
        }
        if (!previa.deficiencias.isEmpty()) {
            linha(texto, contexto.getString(R.string.cand_previa_deficiencia, String.join(", ", previa.deficiencias)));
            algo = true;
        }
        if (previa.canaisPreferidos || previa.canaisAEvitar || previa.melhorHorario) {
            linha(texto, contexto.getString(R.string.cand_previa_comunicacao));
            algo = true;
        }
        if (previa.observacaoDeAdaptacao || previa.observacaoDeComunicacao) {
            linha(texto, contexto.getString(R.string.cand_previa_observacoes));
            algo = true;
        }
        if (previa.outra != null && !previa.outra.isEmpty()) {
            linha(texto, contexto.getString(R.string.cand_previa_outra, previa.outra));
            algo = true;
        }
        if (!algo) {
            linha(texto, contexto.getString(R.string.cand_previa_nada));
        }
        if (!previa.naoCompartilhado.isEmpty()) {
            List<String> traduzidos = new ArrayList<>();
            for (String item : previa.naoCompartilhado) {
                traduzidos.add(Frases.t(item));
            }
            linha(texto, contexto.getString(R.string.cand_previa_nao_compartilhado, String.join("; ", traduzidos)));
        }
        return texto.toString();
    }

    private static void linha(StringBuilder texto, String linha) {
        texto.append("\n\n").append(linha);
    }

    private static String vazioSeNulo(String valor) {
        return valor == null ? "" : valor;
    }
}
