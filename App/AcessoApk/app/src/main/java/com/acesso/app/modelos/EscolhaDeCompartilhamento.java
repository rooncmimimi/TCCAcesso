package com.acesso.app.modelos;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * As ESCOLHAS da pessoa sobre o que compartilhar numa candidatura (o corpo "compartilhar" de
 * POST /api/vagas/:id/candidaturas). Tudo começa desligado: sem escolha, nada de acessibilidade vai para a
 * empresa. O conteúdo nunca sai do app; o servidor o lê do perfil.
 */
public class EscolhaDeCompartilhamento {

    /** Limite do texto livre "outra necessidade" (LIMITES.outraNecessidade, no servidor). */
    public static final int LIMITE_OUTRA = 300;

    public final List<String> adaptacoes = new ArrayList<>();
    public boolean canaisPreferidos;
    public boolean canaisAEvitar;
    public boolean melhorHorario;
    public boolean deficiencia;
    public boolean observacaoDeAdaptacao;
    public boolean observacaoDeComunicacao;
    public String outra = "";

    /** Se a escolha leva algo para a empresa (então é preciso a confirmação da autorização). */
    public boolean temAlgo() {
        return !adaptacoes.isEmpty() || canaisPreferidos || canaisAEvitar || melhorHorario || deficiencia
                || observacaoDeAdaptacao || observacaoDeComunicacao || !outraLimpa().isEmpty();
    }

    public String outraLimpa() {
        String limpa = outra == null ? "" : outra.trim();
        return limpa.length() > LIMITE_OUTRA ? limpa.substring(0, LIMITE_OUTRA) : limpa;
    }

    /** Corpo no formato de validarCriacaoCandidatura ("compartilhar"). */
    public JsonObject paraJson() {
        JsonObject corpo = new JsonObject();
        JsonArray chaves = new JsonArray();
        for (String chave : adaptacoes) {
            chaves.add(chave);
        }
        corpo.add("adaptacoes", chaves);
        JsonObject comunicacao = new JsonObject();
        comunicacao.addProperty("canaisPreferidos", canaisPreferidos);
        comunicacao.addProperty("canaisAEvitar", canaisAEvitar);
        comunicacao.addProperty("melhorHorario", melhorHorario);
        corpo.add("comunicacao", comunicacao);
        corpo.addProperty("deficiencia", deficiencia);
        corpo.addProperty("observacaoDeAdaptacao", observacaoDeAdaptacao);
        corpo.addProperty("observacaoDeComunicacao", observacaoDeComunicacao);
        String livre = outraLimpa();
        if (!livre.isEmpty()) {
            corpo.addProperty("outra", livre);
        }
        return corpo;
    }
}
