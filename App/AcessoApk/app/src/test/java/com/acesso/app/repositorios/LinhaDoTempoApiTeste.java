package com.acesso.app.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.acesso.app.modelos.ItemLinhaDoTempo;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.time.Instant;
import java.util.List;

/** A linha do tempo do perfil (GET /postagens/usuario/:id/linha-do-tempo): publicações e compartilhamentos. */
public class LinhaDoTempoApiTeste {

    private static final long AGORA = Instant.parse("2026-12-02T12:00:00Z").toEpochMilli();

    private static JsonObject json(String texto) {
        return JsonParser.parseString(texto).getAsJsonObject();
    }

    /** Formato real da resposta (uma publicação da própria pessoa). */
    @Test
    public void leUmaPublicacaoDaPropriaPessoa() {
        List<ItemLinhaDoTempo> itens = LeitoresConteudoApi.linhaDoTempo(json("{\"sucesso\":true,\"total\":1,\"itens\":[{"
                + "\"tipo\":\"postagem\",\"id\":\"p1\",\"criadoEm\":\"2026-12-02T09:00:00.000Z\",\"postagem\":{"
                + "\"id\":\"p1\",\"conteudo\":\"Hoje fiz uma entrevista.\",\"mencoes\":[],\"criadoEm\":\"2026-12-02T09:00:00.000Z\","
                + "\"usuario\":{\"id\":\"u1\",\"nome\":\"Mariana Alves Costa\",\"tipoUsuario\":\"candidato\"},"
                + "\"anexos\":[],\"totalCurtidas\":6,\"curtidoPorMim\":false,\"totalComentarios\":3}}]}"), AGORA);

        assertEquals(1, itens.size());
        assertFalse(itens.get(0).compartilhamento);
        assertEquals("Hoje fiz uma entrevista.", itens.get(0).publicacao.conteudo);
        assertEquals(6, itens.get(0).publicacao.curtidas);
        assertEquals(3, itens.get(0).publicacao.comentarios);
        assertEquals("Mariana Alves Costa", itens.get(0).publicacao.nomeAutor);
        assertEquals("há 3 horas", itens.get(0).quando);
    }

    @Test
    public void compartilhamentoTrazOComentarioEAPublicacaoOriginal() {
        List<ItemLinhaDoTempo> itens = LeitoresConteudoApi.linhaDoTempo(json("{\"itens\":["
                + "{\"tipo\":\"compartilhamento\",\"id\":\"c1\",\"criadoEm\":\"2026-12-01T12:00:00.000Z\",\"comentario\":\"Vale a pena ler!\","
                + "\"postagem\":{\"id\":\"p9\",\"conteudo\":\"Texto original\",\"usuario\":{\"id\":\"u2\",\"nome\":\"Allianz Brasil\",\"tipoUsuario\":\"empresa\"}}}]}"), AGORA);

        assertEquals(1, itens.size());
        assertTrue(itens.get(0).compartilhamento);
        assertEquals("Vale a pena ler!", itens.get(0).comentario);
        assertEquals("Texto original", itens.get(0).publicacao.conteudo);
        assertEquals("Allianz Brasil", itens.get(0).publicacao.nomeAutor);
        assertEquals("ontem", itens.get(0).quando);
    }

    @Test
    public void itemSemPublicacaoOuMalFormadoEhIgnorado() {
        List<ItemLinhaDoTempo> itens = LeitoresConteudoApi.linhaDoTempo(json("{\"itens\":["
                + "{\"tipo\":\"compartilhamento\",\"id\":\"c1\",\"postagem\":null},\"texto solto\","
                + "{\"tipo\":\"postagem\",\"postagem\":{\"id\":\"p2\",\"conteudo\":\"ok\"}}]}"), AGORA);

        assertEquals(1, itens.size());
        assertEquals("ok", itens.get(0).publicacao.conteudo);
        assertTrue(LeitoresConteudoApi.linhaDoTempo(json("{}"), AGORA).isEmpty());
    }
}
