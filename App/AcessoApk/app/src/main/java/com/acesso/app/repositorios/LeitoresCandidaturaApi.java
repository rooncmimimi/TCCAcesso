package com.acesso.app.repositorios;

import com.acesso.app.modelos.EscolhaDeCompartilhamento;
import com.acesso.app.modelos.OpcoesDeCompartilhamento;
import com.acesso.app.modelos.PreviaDaCandidatura;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Candidatura inclusiva: o que a pessoa pode compartilhar (GET /minha-acessibilidade), a prévia do que a
 * empresa receberia (POST /vagas/:id/candidaturas/previa) e o corpo da candidatura com as escolhas.
 */
final class LeitoresCandidaturaApi {

    private LeitoresCandidaturaApi() {
    }

    /** {@code { minhaAcessibilidade: { adaptacoes, observacao, comunicacao, deficiencias } }} */
    static OpcoesDeCompartilhamento opcoes(JsonObject json) {
        OpcoesDeCompartilhamento opcoes = new OpcoesDeCompartilhamento();
        JsonObject minha = LeitoresConteudoApi.objeto(json, "minhaAcessibilidade");
        if (minha == null) {
            return opcoes;
        }
        for (JsonElement item : LeitoresConteudoApi.lista(minha, "adaptacoes")) {
            if (item.isJsonPrimitive()) {
                opcoes.adaptacoes.add(item.getAsString());
            }
        }
        opcoes.temObservacaoDeAdaptacao = preenchido(LeitoresConteudoApi.texto(minha, "observacao"));
        JsonObject comunicacao = LeitoresConteudoApi.objeto(minha, "comunicacao");
        if (comunicacao != null) {
            opcoes.temCanaisPreferidos = LeitoresConteudoApi.lista(comunicacao, "canaisPreferidos").size() > 0;
            opcoes.temCanaisAEvitar = LeitoresConteudoApi.lista(comunicacao, "canaisAEvitar").size() > 0;
            opcoes.temMelhorHorario = preenchido(LeitoresConteudoApi.texto(comunicacao, "melhorHorario"));
            opcoes.temObservacaoDeComunicacao = preenchido(LeitoresConteudoApi.texto(comunicacao, "observacao"));
        }
        for (JsonElement item : LeitoresConteudoApi.lista(minha, "deficiencias")) {
            if (item.isJsonObject()) {
                String nome = LeitoresConteudoApi.texto(item.getAsJsonObject(), "nome");
                if (nome != null) {
                    opcoes.deficiencias.add(nome);
                }
            }
        }
        return opcoes;
    }

    /** {@code { previa: { vaga, dadosProfissionais, adaptacoes: { itens, total }, naoCompartilhado } }} */
    static PreviaDaCandidatura previa(JsonObject json) {
        PreviaDaCandidatura previa = new PreviaDaCandidatura();
        JsonObject raiz = LeitoresConteudoApi.objeto(json, "previa");
        if (raiz == null) {
            return previa;
        }
        JsonObject vaga = LeitoresConteudoApi.objeto(raiz, "vaga");
        previa.empresa = LeitoresConteudoApi.texto(vaga, "empresa");
        previa.tituloDaVaga = LeitoresConteudoApi.texto(vaga, "titulo");
        JsonObject dados = LeitoresConteudoApi.objeto(raiz, "dadosProfissionais");
        previa.nome = LeitoresConteudoApi.texto(dados, "nome");
        previa.email = LeitoresConteudoApi.texto(dados, "emailDeContato");
        previa.tituloProfissional = LeitoresConteudoApi.texto(dados, "tituloProfissional");
        previa.cidade = LeitoresConteudoApi.texto(dados, "cidade");
        previa.estado = LeitoresConteudoApi.texto(dados, "estado");

        JsonObject adaptacoes = LeitoresConteudoApi.objeto(raiz, "adaptacoes");
        JsonObject itens = LeitoresConteudoApi.objeto(adaptacoes, "itens");
        for (JsonElement item : LeitoresConteudoApi.lista(itens, "adaptacoes")) {
            if (item.isJsonObject()) {
                String chave = LeitoresConteudoApi.texto(item.getAsJsonObject(), "chave");
                if (chave != null) {
                    previa.adaptacoes.add(chave);
                }
            }
        }
        for (JsonElement item : LeitoresConteudoApi.lista(itens, "deficiencias")) {
            if (item.isJsonObject()) {
                String nome = LeitoresConteudoApi.texto(item.getAsJsonObject(), "nome");
                if (nome != null) {
                    previa.deficiencias.add(nome);
                }
            }
        }
        JsonObject comunicacao = LeitoresConteudoApi.objeto(itens, "comunicacao");
        if (comunicacao != null) {
            previa.canaisPreferidos = comunicacao.has("canaisPreferidos");
            previa.canaisAEvitar = comunicacao.has("canaisAEvitar");
            previa.melhorHorario = comunicacao.has("melhorHorario");
        }
        JsonObject observacoes = LeitoresConteudoApi.objeto(itens, "observacoes");
        if (observacoes != null) {
            previa.observacaoDeAdaptacao = observacoes.has("adaptacao");
            previa.observacaoDeComunicacao = observacoes.has("comunicacao");
        }
        previa.outra = LeitoresConteudoApi.texto(itens, "outra");
        for (JsonElement item : LeitoresConteudoApi.lista(raiz, "naoCompartilhado")) {
            if (item.isJsonPrimitive()) {
                previa.naoCompartilhado.add(item.getAsString());
            }
        }
        return previa;
    }

    /** Corpo da prévia: só as escolhas. */
    static JsonObject corpoDaPrevia(EscolhaDeCompartilhamento escolha) {
        JsonObject corpo = new JsonObject();
        corpo.add("compartilhar", escolha.paraJson());
        return corpo;
    }

    /**
     * Corpo de POST /vagas/:id/candidaturas: mensagem (opcional) e, só se a pessoa escolheu compartilhar algo, as
     * escolhas e a confirmação da autorização ({@code aceita}). Sem escolha, o corpo é o mesmo de antes.
     */
    static JsonObject corpoDaCandidatura(String mensagem, EscolhaDeCompartilhamento escolha, boolean aceita) {
        JsonObject corpo = LeitoresConteudoApi.corpoCandidatura(mensagem);
        if (escolha != null && escolha.temAlgo()) {
            corpo.add("compartilhar", escolha.paraJson());
            corpo.addProperty("aceita", aceita);
        }
        return corpo;
    }

    private static boolean preenchido(String texto) {
        return texto != null && !texto.trim().isEmpty();
    }
}
