package com.acesso.app.utilitarios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.After;
import org.junit.Test;

/** A tradução por frase: o português é a chave, e o que não tem tradução aparece como veio. */
public class FrasesTeste {

    @After
    public void voltarAoPortugues() {
        Frases.definirIdioma("pt");
    }

    @Test
    public void emPortuguesNadaMuda() {
        Frases.definirIdioma("pt");
        assertEquals("Informe seu e-mail.", Frases.t("Informe seu e-mail."));
        assertNull(Frases.t(null));
    }

    @Test
    public void traduzAFraseExataParaIngles() {
        Frases.definirIdioma("en");
        assertEquals("Enter your email.", Frases.t("Informe seu e-mail."));
        assertEquals("Job not found.", Frases.t("Vaga não encontrada."));
    }

    @Test
    public void traduzAFraseExataParaEspanhol() {
        Frases.definirIdioma("es");
        assertEquals("Escribe tu correo electrónico.", Frases.t("Informe seu e-mail."));
    }

    @Test
    public void fraseSemTraducaoVoltaComoVeio() {
        Frases.definirIdioma("en");
        String desconhecida = "Esta frase não existe em tabela nenhuma.";
        assertSame(desconhecida, Frases.t(desconhecida));
    }

    @Test
    public void moldeComValoresPreencheAsLacunas() {
        Frases.definirIdioma("en");
        assertEquals("The password must be between 8 and 72 characters.",
                Frases.t("A senha deve ter entre {0} e {1} caracteres.", 8, 72));
        Frases.definirIdioma("pt");
        assertEquals("A senha deve ter entre 8 e 72 caracteres.",
                Frases.t("A senha deve ter entre {0} e {1} caracteres.", 8, 72));
    }

    @Test
    public void mensagemDoServidorComValorCasaComOMolde() {
        // O servidor manda a frase já preenchida; a tabela guarda o molde (como no Site).
        Frases.definirIdioma("en");
        assertEquals("The post can have at most 3000 characters.", Frases.t("A publicação pode ter no máximo 3000 caracteres."));
        Frases.definirIdioma("es");
        assertEquals("hace 5 minutos", Frases.t("há 5 minutos"));
    }

    @Test
    public void idiomaDesconhecidoViraPortugues() {
        Frases.definirIdioma("fr");
        assertEquals("pt", Frases.idioma());
        Frases.definirIdioma(null);
        assertEquals("pt", Frases.idioma());
        Frases.definirIdioma("EN");
        assertEquals("en", Frases.idioma());
    }
}
