package com.acesso.app.utilitarios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.acesso.app.modelos.Mencao;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** As mesmas regras do Site (lib/mencoes.test.ts e lib/hashtags.test.ts) para marcações e hashtags. */
public class TrechosDeTextoTeste {

    private static final Mencao CARREFOUR = new Mencao("c", "Grupo Carrefour Brasil");

    private static List<String> textos(List<TrechosDeTexto.Trecho> trechos) {
        List<String> lista = new ArrayList<>();
        for (TrechosDeTexto.Trecho t : trechos) {
            lista.add(t.texto);
        }
        return lista;
    }

    @Test
    public void achaOTermoDepoisDoArrobaInclusiveComEspaco() {
        TrechosDeTexto.EmDigitacao d = TrechosDeTexto.mencaoEmDigitacao("Parabéns @Grupo Car", 19, null);
        assertNotNull(d);
        assertEquals(9, d.inicio);
        assertEquals("Grupo Car", d.termo);
        assertEquals("a", TrechosDeTexto.mencaoEmDigitacao("@a", 2, null).termo);
    }

    @Test
    public void arrobaSoAbreNoComecoDeUmaPalavra() {
        assertNull(TrechosDeTexto.mencaoEmDigitacao("escreva para ana@site", 21, null));
        assertEquals("Ana", TrechosDeTexto.mencaoEmDigitacao("(@Ana", 5, null).termo);
        assertNull(TrechosDeTexto.mencaoEmDigitacao("me encontre @ ", 14, null));
        assertNull(TrechosDeTexto.mencaoEmDigitacao("@Ana\nolá", 8, null));
    }

    @Test
    public void umNomeJaEscolhidoNaoAbreAListaDeNovo() {
        List<Mencao> m = Collections.singletonList(CARREFOUR);
        assertNull(TrechosDeTexto.mencaoEmDigitacao("Oi @Grupo Carrefour Brasil ", 27, m));
        assertEquals("Ana", TrechosDeTexto.mencaoEmDigitacao("Oi @Grupo Carrefour Brasil e @Ana", 33, m).termo);
    }

    @Test
    public void insereONomeEPosicionaOCursorDepois() {
        assertEquals("Parabéns @Grupo Carrefour Brasil ",
                TrechosDeTexto.inserirMencao("Parabéns @Gru", 9, 13, "Grupo Carrefour Brasil"));
        assertEquals("oi @Grupo pessoal", TrechosDeTexto.inserirMencao("oi @Gru pessoal", 3, 7, "Grupo"));
    }

    @Test
    public void tiraAMarcacaoDoNomeApagadoERespeitaOLimite() {
        Mencao ana = new Mencao("1", "Ana");
        Mencao beto = new Mencao("2", "Beto");
        assertEquals(1, TrechosDeTexto.mencoesPresentes("Oi @Ana", Arrays.asList(ana, beto)).size());
        List<Mencao> muitas = new ArrayList<>();
        for (int i = 0; i < TrechosDeTexto.MAXIMO_DE_MENCOES; i++) {
            muitas.add(new Mencao(String.valueOf(i), "P" + i));
        }
        List<Mencao> r = TrechosDeTexto.adicionarMencao(muitas, beto);
        assertEquals(TrechosDeTexto.MAXIMO_DE_MENCOES, r.size());
        assertEquals("2", r.get(r.size() - 1).usuarioId);
    }

    @Test
    public void separaAMarcacaoComOIdDoPerfil() {
        List<TrechosDeTexto.Trecho> t = TrechosDeTexto.dividir(
                "Obrigado, @Grupo Carrefour Brasil! Até logo.", Collections.singletonList(CARREFOUR));
        assertEquals(Arrays.asList("Obrigado, ", "@Grupo Carrefour Brasil", "! Até logo."), textos(t));
        assertTrue(t.get(1).ehMencao());
        assertEquals("c", t.get(1).usuarioId);
        assertFalse(t.get(0).ehMencao());
    }

    @Test
    public void marcacaoSoComoPalavraInteiraENomeLongoGanha() {
        Mencao ana = new Mencao("1", "Ana");
        assertEquals(Collections.singletonList("@Ananias"),
                textos(TrechosDeTexto.dividir("@Ananias", Collections.singletonList(ana))));
        assertEquals(Collections.singletonList("x@Ana.com"),
                textos(TrechosDeTexto.dividir("x@Ana.com", Collections.singletonList(ana))));
        List<TrechosDeTexto.Trecho> t = TrechosDeTexto.dividir("@Grupo Carrefour Brasil",
                Arrays.asList(new Mencao("g", "Grupo Carrefour"), CARREFOUR));
        assertEquals(1, t.size());
        assertEquals("c", t.get(0).usuarioId);
    }

    @Test
    public void marcacaoQueNaoEstaNoTextoNaoViraLink() {
        List<TrechosDeTexto.Trecho> t = TrechosDeTexto.dividir("Thanks, Grupo Carrefour Brasil!",
                Collections.singletonList(CARREFOUR));
        assertEquals(1, t.size());
        assertFalse(t.get(0).ehMencao());
    }

    @Test
    public void separaAsHashtagsSemOJogoDaVelha() {
        List<TrechosDeTexto.Trecho> t = TrechosDeTexto.dividir("Veja #Vagas e #VagasPCD hoje", null);
        assertEquals(Arrays.asList("Veja ", "#Vagas", " e ", "#VagasPCD", " hoje"), textos(t));
        assertTrue(t.get(1).ehHashtag());
        assertEquals("Vagas", t.get(1).tag);
        assertEquals("VagasPCD", t.get(3).tag);
    }

    @Test
    public void hashtagAcentuadaTerminaNaPontuacao() {
        List<TrechosDeTexto.Trecho> t = TrechosDeTexto.dividir("#DiaDoSíndico!", null);
        assertEquals(Arrays.asList("#DiaDoSíndico", "!"), textos(t));
        assertEquals("DiaDoSíndico", t.get(0).tag);
    }

    @Test
    public void numeroEEnderecoNaoSaoHashtag() {
        for (String texto : new String[]{"#1 Marca Global, posição #26", "a#b", "https://site.com/p#secao", "##dupla", "&#x27;"}) {
            List<TrechosDeTexto.Trecho> t = TrechosDeTexto.dividir(texto, null);
            assertEquals(texto, 1, t.size());
            assertFalse(texto, t.get(0).ehHashtag());
        }
    }

    @Test
    public void marcacaoEHashtagNoMesmoTexto() {
        List<TrechosDeTexto.Trecho> t = TrechosDeTexto.dividir("Oi @Grupo Carrefour Brasil #PartiuReciclar",
                Collections.singletonList(CARREFOUR));
        assertEquals(Arrays.asList("Oi ", "@Grupo Carrefour Brasil", " ", "#PartiuReciclar"), textos(t));
        assertTrue(t.get(1).ehMencao());
        assertTrue(t.get(3).ehHashtag());
    }
}
