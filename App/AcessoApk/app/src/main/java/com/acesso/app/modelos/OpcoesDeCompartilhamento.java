package com.acesso.app.modelos;

import java.util.ArrayList;
import java.util.List;

/**
 * O que a pessoa tem registrado em "Minha acessibilidade" (GET /api/minha-acessibilidade) e, por isso, pode
 * escolher compartilhar com a empresa numa candidatura. Só leitura: quem monta o conteúdo enviado à empresa é
 * o servidor, a partir do perfil. O app só manda as ESCOLHAS ({@link EscolhaDeCompartilhamento}).
 */
public class OpcoesDeCompartilhamento {

    /** Chaves das adaptações que a pessoa registrou (ex.: "interprete_libras"). */
    public final List<String> adaptacoes = new ArrayList<>();
    public boolean temCanaisPreferidos;
    public boolean temCanaisAEvitar;
    public boolean temMelhorHorario;
    public boolean temObservacaoDeAdaptacao;
    public boolean temObservacaoDeComunicacao;
    /** Nomes das categorias de deficiência declaradas. */
    public final List<String> deficiencias = new ArrayList<>();

    /** Nada registrado: não há o que compartilhar (a candidatura segue só com a mensagem). */
    public boolean estaVazia() {
        return adaptacoes.isEmpty() && !temCanaisPreferidos && !temCanaisAEvitar && !temMelhorHorario
                && !temObservacaoDeAdaptacao && !temObservacaoDeComunicacao && deficiencias.isEmpty();
    }
}
