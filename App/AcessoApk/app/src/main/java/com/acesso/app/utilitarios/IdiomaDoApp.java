package com.acesso.app.utilitarios;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * Idioma do app: português, inglês ou espanhol. Por padrão acompanha o idioma do aparelho; a pessoa pode fixar
 * outro (o Android guarda a escolha por app). Os textos de {@code res/values-*} trocam sozinhos com o idioma; as
 * mensagens que vivem no código passam por {@link Frases}, que este objeto mantém em dia.
 */
public final class IdiomaDoApp {

    /** Códigos aceitos; o aparelho em outro idioma cai no português. */
    public static final String[] CODIGOS = {"pt", "en", "es"};

    private IdiomaDoApp() {
    }

    /** O idioma em uso agora: o escolhido para o app ou, sem escolha, o do aparelho (só pt, en e es existem). */
    public static String atual() {
        LocaleListCompat escolhido = AppCompatDelegate.getApplicationLocales();
        String lingua = !escolhido.isEmpty() && escolhido.get(0) != null
                ? escolhido.get(0).getLanguage()
                : Locale.getDefault().getLanguage();
        for (String codigo : CODIGOS) {
            if (codigo.equals(lingua)) {
                return codigo;
            }
        }
        return "pt";
    }

    /** O idioma que a pessoa fixou para o app, ou {@code ""} se ela deixou seguir o aparelho. */
    public static String fixado() {
        LocaleListCompat escolhido = AppCompatDelegate.getApplicationLocales();
        return escolhido.isEmpty() || escolhido.get(0) == null ? "" : escolhido.get(0).getLanguage();
    }

    /** Põe as mensagens do código no idioma em uso. Chamar quando o app abre. */
    public static void sincronizarFrases() {
        Frases.definirIdioma(atual());
    }

    /**
     * Fixa o idioma do app ({@code "pt"}, {@code "en"}, {@code "es"}) ou volta a seguir o aparelho ({@code ""}). O
     * Android recria as telas abertas; quem chama deve reabrir a área logada do zero, para as listas já carregadas
     * serem buscadas de novo no idioma novo.
     */
    public static void escolher(String codigo) {
        AppCompatDelegate.setApplicationLocales(codigo == null || codigo.isEmpty()
                ? LocaleListCompat.getEmptyLocaleList()
                : LocaleListCompat.forLanguageTags(codigo));
        Frases.definirIdioma(codigo == null || codigo.isEmpty() ? Locale.getDefault().getLanguage() : codigo);
    }
}
