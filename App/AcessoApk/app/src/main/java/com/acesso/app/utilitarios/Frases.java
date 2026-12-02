package com.acesso.app.utilitarios;

import com.acesso.app.recursos.FrasesTraduzidas;

import java.util.Locale;
import java.util.Map;

/**
 * Tradução pela própria frase em português, para o que não vive em {@code res/values}: as mensagens que o
 * servidor devolve (já escritas em português), as dos validadores e as montadas no código. O português é a
 * própria chave, então uma frase sem tradução aparece em português e nada some da tela.
 *
 * <p>O idioma é um valor do processo ({@link #definirIdioma}), ajustado quando o app abre e quando a pessoa
 * troca de idioma. O padrão é o português, que é também o que os testes de unidade esperam.
 *
 * <p>As frases com valores usam {@code {0}}, {@code {1}}: {@link #t(String, Object...)}.
 */
public final class Frases {

    private static volatile String idioma = "pt";

    private Frases() {
    }

    /** "pt", "en" ou "es"; qualquer outro valor vira "pt". */
    public static void definirIdioma(String codigo) {
        String limpo = codigo == null ? "pt" : codigo.toLowerCase(Locale.ROOT);
        idioma = "en".equals(limpo) || "es".equals(limpo) ? limpo : "pt";
    }

    public static String idioma() {
        return idioma;
    }

    /** A frase no idioma em uso; sem tradução, a própria frase. */
    public static String t(String frase) {
        if (frase == null || "pt".equals(idioma)) {
            return frase;
        }
        Map<String, String> tabela = "en".equals(idioma) ? FrasesTraduzidas.EN : FrasesTraduzidas.ES;
        String traduzida = tabela.get(frase);
        return traduzida != null ? traduzida : frase;
    }

    /** Frase com valores: {@code Frases.t("Aguarde {0} segundos.", 30)}. A tradução usa os mesmos {0}, {1}... */
    public static String t(String frase, Object... valores) {
        String texto = t(frase);
        if (texto == null) {
            return null;
        }
        for (int i = 0; i < valores.length; i++) {
            texto = texto.replace("{" + i + "}", String.valueOf(valores[i]));
        }
        return texto;
    }
}
