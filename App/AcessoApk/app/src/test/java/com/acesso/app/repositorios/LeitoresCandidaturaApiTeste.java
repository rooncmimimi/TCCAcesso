package com.acesso.app.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.acesso.app.modelos.EscolhaDeCompartilhamento;
import com.acesso.app.modelos.OpcoesDeCompartilhamento;
import com.acesso.app.modelos.PreviaDaCandidatura;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

/**
 * Candidatura inclusiva: o app só manda as ESCOLHAS; o conteúdo vem do servidor. Os formatos seguem
 * validarCriacaoCandidatura e as respostas reais de GET /minha-acessibilidade e de POST .../candidaturas/previa.
 */
public class LeitoresCandidaturaApiTeste {

    private static JsonObject json(String texto) {
        return JsonParser.parseString(texto).getAsJsonObject();
    }

    @Test
    public void semEscolhaACandidaturaVaiComSoAMensagemENadaDeCompartilhar() {
        JsonObject corpo = LeitoresCandidaturaApi.corpoDaCandidatura("Olá", new EscolhaDeCompartilhamento(), false);

        assertEquals("Olá", corpo.get("mensagem").getAsString());
        assertFalse(corpo.has("compartilhar"));
        assertFalse(corpo.has("aceita"));
    }

    @Test
    public void comEscolhaVaiASelecaoEAConfirmacaoDaAutorizacao() {
        EscolhaDeCompartilhamento escolha = new EscolhaDeCompartilhamento();
        escolha.adaptacoes.add("interprete_libras");
        escolha.adaptacoes.add("legendas");
        escolha.canaisPreferidos = true;
        escolha.deficiencia = true;
        escolha.outra = "  Prefiro conversar por escrito  ";

        JsonObject corpo = LeitoresCandidaturaApi.corpoDaCandidatura("", escolha, true);

        JsonObject compartilhar = corpo.getAsJsonObject("compartilhar");
        assertEquals(2, compartilhar.getAsJsonArray("adaptacoes").size());
        assertEquals("interprete_libras", compartilhar.getAsJsonArray("adaptacoes").get(0).getAsString());
        assertTrue(compartilhar.getAsJsonObject("comunicacao").get("canaisPreferidos").getAsBoolean());
        assertFalse(compartilhar.getAsJsonObject("comunicacao").get("canaisAEvitar").getAsBoolean());
        assertTrue(compartilhar.get("deficiencia").getAsBoolean());
        assertFalse(compartilhar.get("observacaoDeAdaptacao").getAsBoolean());
        assertEquals("Prefiro conversar por escrito", compartilhar.get("outra").getAsString());
        assertTrue(corpo.get("aceita").getAsBoolean());
        // O servidor valida isBoolean({ strict: true }): precisam ser booleanos de verdade, não texto.
        assertTrue(compartilhar.get("deficiencia").getAsJsonPrimitive().isBoolean());
    }

    @Test
    public void escolhaSoComTextoLivreTambemContaComoCompartilhar() {
        EscolhaDeCompartilhamento escolha = new EscolhaDeCompartilhamento();
        assertFalse(escolha.temAlgo());
        escolha.outra = "   ";
        assertFalse(escolha.temAlgo());
        escolha.outra = "Preciso de tempo adicional";
        assertTrue(escolha.temAlgo());
    }

    @Test
    public void textoLivreLongoEhCortadoNoLimiteDoServidor() {
        EscolhaDeCompartilhamento escolha = new EscolhaDeCompartilhamento();
        StringBuilder longo = new StringBuilder();
        for (int i = 0; i < 400; i++) {
            longo.append('a');
        }
        escolha.outra = longo.toString();

        assertEquals(EscolhaDeCompartilhamento.LIMITE_OUTRA, escolha.outraLimpa().length());
    }

    @Test
    public void corpoDaPreviaTrazSoAsEscolhas() {
        EscolhaDeCompartilhamento escolha = new EscolhaDeCompartilhamento();
        escolha.adaptacoes.add("tempo_adicional");

        JsonObject corpo = LeitoresCandidaturaApi.corpoDaPrevia(escolha);

        assertEquals(1, corpo.keySet().size());
        assertEquals("tempo_adicional", corpo.getAsJsonObject("compartilhar").getAsJsonArray("adaptacoes").get(0).getAsString());
    }

    /** Resposta real de GET /minha-acessibilidade (conta de demonstração). */
    @Test
    public void leAsOpcoesQueAPessoaRegistrou() {
        OpcoesDeCompartilhamento opcoes = LeitoresCandidaturaApi.opcoes(json("{\"sucesso\":true,\"minhaAcessibilidade\":{"
                + "\"adaptacoes\":[\"interprete_libras\",\"legendas\",\"instrucoes_escritas\"],\"observacao\":null,"
                + "\"comunicacao\":{\"canaisPreferidos\":[],\"canaisAEvitar\":[],\"melhorHorario\":null,\"observacao\":null},"
                + "\"privacidade\":{\"exibirDeficienciaNoPerfil\":false},"
                + "\"deficiencias\":[{\"id\":\"50ed0c6d\",\"nome\":\"Deficiência auditiva\"}]}}"));

        assertEquals(3, opcoes.adaptacoes.size());
        assertEquals("legendas", opcoes.adaptacoes.get(1));
        assertEquals(1, opcoes.deficiencias.size());
        assertEquals("Deficiência auditiva", opcoes.deficiencias.get(0));
        assertFalse(opcoes.temObservacaoDeAdaptacao);
        assertFalse(opcoes.temCanaisPreferidos);
        assertFalse(opcoes.estaVazia());
    }

    @Test
    public void quemNaoRegistrouNadaTemOpcoesVazias() {
        assertTrue(LeitoresCandidaturaApi.opcoes(json("{\"sucesso\":true,\"minhaAcessibilidade\":{\"adaptacoes\":[],"
                + "\"observacao\":\"\",\"comunicacao\":{\"canaisPreferidos\":[],\"canaisAEvitar\":[],\"melhorHorario\":\"  \"},"
                + "\"deficiencias\":[]}}")).estaVazia());
        assertTrue(LeitoresCandidaturaApi.opcoes(json("{}")).estaVazia());
    }

    /** Resposta real de POST /vagas/:id/candidaturas/previa. */
    @Test
    public void lePreviaDoQueAEmpresaReceberia() {
        PreviaDaCandidatura previa = LeitoresCandidaturaApi.previa(json("{\"sucesso\":true,\"previa\":{"
                + "\"vaga\":{\"id\":\"89a7\",\"titulo\":\"Vendedor(a)\",\"empresa\":\"Lojas Renner\"},"
                + "\"dadosProfissionais\":{\"nome\":\"Mariana Alves Costa\",\"emailDeContato\":\"mariana.costa@acesso.test\","
                + "\"tituloProfissional\":\"Assistente de Vendas\",\"cidade\":\"Recife\",\"estado\":\"PE\"},"
                + "\"adaptacoes\":{\"itens\":{\"adaptacoes\":[{\"chave\":\"tempo_adicional\",\"rotulo\":\"Tempo adicional\"}],"
                + "\"deficiencias\":[{\"id\":\"50ed\",\"nome\":\"Deficiência auditiva\"}],"
                + "\"comunicacao\":{\"melhorHorario\":\"manhã\"},\"observacoes\":{\"adaptacao\":\"x\"},\"outra\":\"Texto\"},\"total\":2},"
                + "\"naoCompartilhado\":[\"CPF\",\"Endereço e CEP\"],\"termoVersao\":\"adaptacoes-2026-11\"}}"));

        assertEquals("Lojas Renner", previa.empresa);
        assertEquals("Vendedor(a)", previa.tituloDaVaga);
        assertEquals("Mariana Alves Costa", previa.nome);
        assertEquals(1, previa.adaptacoes.size());
        assertEquals("tempo_adicional", previa.adaptacoes.get(0));
        assertEquals("Deficiência auditiva", previa.deficiencias.get(0));
        assertTrue(previa.melhorHorario);
        assertFalse(previa.canaisPreferidos);
        assertTrue(previa.observacaoDeAdaptacao);
        assertFalse(previa.observacaoDeComunicacao);
        assertEquals("Texto", previa.outra);
        assertEquals(2, previa.naoCompartilhado.size());
    }
}
