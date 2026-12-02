package com.acesso.app.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.acesso.app.modelos.Mencao;
import com.acesso.app.modelos.NovaPublicacao;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.util.Map;

/** O multipart de POST /postagens: nomes de campo e formatos que o servidor espera (PostagemService.criar). */
public class CamposDaPublicacaoTeste {

    private static NovaPublicacao.Anexo foto(String nome, String descricao) {
        NovaPublicacao.Anexo anexo = new NovaPublicacao.Anexo(nome, "image/jpeg", new byte[]{1, 2, 3});
        anexo.descricao = descricao;
        return anexo;
    }

    @Test
    public void soTextoVaiSoComOConteudo() {
        NovaPublicacao publicacao = new NovaPublicacao();
        publicacao.conteudo = "  Olá  ";

        Map<String, String> campos = LeitoresConteudoApi.camposDaPublicacao(publicacao);

        assertEquals(1, campos.size());
        assertEquals("Olá", campos.get("conteudo"));
    }

    @Test
    public void descricoesVaoComoJsonNoIndiceDeCadaArquivo() {
        NovaPublicacao publicacao = new NovaPublicacao();
        publicacao.conteudo = "Foto";
        publicacao.anexos.add(foto("a.jpg", "Cartaz azul"));
        publicacao.anexos.add(foto("b.jpg", "  "));

        JsonArray descricoes = JsonParser.parseString(
                LeitoresConteudoApi.camposDaPublicacao(publicacao).get("descricoesAnexos")).getAsJsonArray();

        assertEquals(2, descricoes.size());
        assertEquals("Cartaz azul", descricoes.get(0).getAsString());
        assertEquals("", descricoes.get(1).getAsString());
    }

    @Test
    public void semNenhumaDescricaoOCampoNemVai() {
        NovaPublicacao publicacao = new NovaPublicacao();
        publicacao.anexos.add(foto("a.jpg", ""));

        assertFalse(LeitoresConteudoApi.camposDaPublicacao(publicacao).containsKey("descricoesAnexos"));
    }

    @Test
    public void descricaoLongaEhCortadaNoLimiteDoServidor() {
        StringBuilder longa = new StringBuilder();
        for (int i = 0; i < 700; i++) {
            longa.append('x');
        }
        NovaPublicacao publicacao = new NovaPublicacao();
        publicacao.anexos.add(foto("a.jpg", longa.toString()));

        JsonArray descricoes = JsonParser.parseString(
                LeitoresConteudoApi.camposDaPublicacao(publicacao).get("descricoesAnexos")).getAsJsonArray();

        assertEquals(NovaPublicacao.LIMITE_DA_DESCRICAO, descricoes.get(0).getAsString().length());
    }

    @Test
    public void marcacoesVaoComoJsonDeUsuarioIdENome() {
        NovaPublicacao publicacao = new NovaPublicacao();
        publicacao.conteudo = "Oi @Atacadão";
        publicacao.mencoes.add(new Mencao("u-1", "Atacadão"));

        JsonArray mencoes = JsonParser.parseString(
                LeitoresConteudoApi.camposDaPublicacao(publicacao).get("mencoes")).getAsJsonArray();

        assertEquals(1, mencoes.size());
        assertEquals("u-1", mencoes.get(0).getAsJsonObject().get("usuarioId").getAsString());
        assertEquals("Atacadão", mencoes.get(0).getAsJsonObject().get("nome").getAsString());
    }

    @Test
    public void contaAsImagensSemDescricaoMasNaoOsVideos() {
        NovaPublicacao publicacao = new NovaPublicacao();
        publicacao.anexos.add(foto("a.jpg", "tem"));
        publicacao.anexos.add(foto("b.jpg", ""));
        publicacao.anexos.add(new NovaPublicacao.Anexo("v.mp4", "video/mp4", new byte[]{1}));

        assertEquals(1, publicacao.imagensSemDescricao());
        assertTrue(publicacao.anexos.get(2).ehVideo());
    }
}
