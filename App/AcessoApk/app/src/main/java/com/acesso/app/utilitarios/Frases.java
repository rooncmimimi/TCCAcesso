package com.acesso.app.utilitarios;

import com.acesso.app.recursos.FrasesTraduzidas;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tradução pela própria frase em português, para o que não vive em {@code res/values}: as mensagens que o
 * servidor devolve (já escritas em português), as dos validadores e as montadas no código. O português é a
 * própria chave, então uma frase sem tradução aparece em português e nada some da tela.
 *
 * <p>Mesmo desenho do Site (Frontend/src/i18n/frases/servidor.ts): a frase exata vale primeiro; depois, os moldes
 * com {@code {0}}, {@code {1}} (o trecho que varia — um nome, um número, o título de uma vaga — passa como veio).
 *
 * <p>O idioma é um valor do processo ({@link #definirIdioma}), ajustado quando o app abre e quando a pessoa troca
 * de idioma. O padrão é o português, que é também o que os testes de unidade esperam.
 */
public final class Frases {

    private static final Pattern VAGA = Pattern.compile("\\{(\\d)\\}");

    private static volatile String idioma = "pt";
    private static Map<String, String> exatasEn;
    private static Map<String, String> exatasEs;
    private static List<Molde> moldesEn;
    private static List<Molde> moldesEs;

    private Frases() {
    }

    private static final class Molde {
        final Pattern padrao;
        final int[] vagas;
        final String destino;
        final int peso;

        Molde(Pattern padrao, int[] vagas, String destino, int peso) {
            this.padrao = padrao;
            this.vagas = vagas;
            this.destino = destino;
            this.peso = peso;
        }
    }

    /** "pt", "en" ou "es"; qualquer outro valor vira "pt". */
    public static void definirIdioma(String codigo) {
        String limpo = codigo == null ? "pt" : codigo.toLowerCase(Locale.ROOT);
        idioma = "en".equals(limpo) || "es".equals(limpo) ? limpo : "pt";
    }

    public static String idioma() {
        return idioma;
    }

    /** A frase no idioma em uso; sem tradução, a própria frase. Serve também para mensagens com valores (moldes). */
    public static String t(String frase) {
        if (frase == null || frase.isEmpty() || "pt".equals(idioma)) {
            return frase;
        }
        preparar();
        boolean ingles = "en".equals(idioma);
        Map<String, String> exatas = ingles ? exatasEn : exatasEs;
        String exata = exatas.get(frase);
        if (exata != null) {
            return exata;
        }
        for (Molde molde : ingles ? moldesEn : moldesEs) {
            Matcher achado = molde.padrao.matcher(frase);
            if (!achado.matches()) {
                continue;
            }
            String[] partes = new String[10];
            for (int i = 0; i < molde.vagas.length; i++) {
                partes[molde.vagas[i]] = achado.group(i + 1);
            }
            Matcher vaga = VAGA.matcher(molde.destino);
            StringBuffer resultado = new StringBuffer();
            while (vaga.find()) {
                String parte = partes[Integer.parseInt(vaga.group(1))];
                vaga.appendReplacement(resultado, Matcher.quoteReplacement(parte == null ? "" : parte));
            }
            vaga.appendTail(resultado);
            return resultado.toString();
        }
        return frase;
    }

    /**
     * Frase com valores: {@code Frases.t("A senha deve ter entre {0} e {1} caracteres.", 8, 72)}. A tradução usa os
     * mesmos {@code {0}}, {@code {1}}.
     */
    public static String t(String molde, Object... valores) {
        if (molde == null) {
            return null;
        }
        String texto = exata(molde);
        for (int i = 0; i < valores.length; i++) {
            texto = texto.replace("{" + i + "}", String.valueOf(valores[i]));
        }
        return texto;
    }

    /** O molde no idioma em uso, só pela frase exata (não tenta casar moldes). */
    private static String exata(String frase) {
        if ("pt".equals(idioma)) {
            return frase;
        }
        preparar();
        String traduzida = ("en".equals(idioma) ? exatasEn : exatasEs).get(frase);
        return traduzida != null ? traduzida : frase;
    }

    private static synchronized void preparar() {
        if (exatasEn != null) {
            return;
        }
        Map<String, String> en = new HashMap<>();
        Map<String, String> es = new HashMap<>();
        List<Molde> moldesDeEn = new ArrayList<>();
        List<Molde> moldesDeEs = new ArrayList<>();
        for (String[] frase : FrasesTraduzidas.todas()) {
            String pt = frase[0];
            if (!VAGA.matcher(pt).find()) {
                en.put(pt, frase[1]);
                es.put(pt, frase[2]);
                continue;
            }
            // Os moldes também ficam nas exatas: "Use no máximo {0} caracteres." com {0} literal (t(molde, valores)).
            en.put(pt, frase[1]);
            es.put(pt, frase[2]);
            moldesDeEn.add(novoMolde(pt, frase[1]));
            moldesDeEs.add(novoMolde(pt, frase[2]));
        }
        // O molde com mais texto fixo primeiro: "{0} comentou: {1}" não pode engolir um mais específico.
        Collections.sort(moldesDeEn, (a, b) -> Integer.compare(b.peso, a.peso));
        Collections.sort(moldesDeEs, (a, b) -> Integer.compare(b.peso, a.peso));
        moldesEn = moldesDeEn;
        moldesEs = moldesDeEs;
        exatasEs = es;
        exatasEn = en;
    }

    private static Molde novoMolde(String pt, String destino) {
        List<Integer> vagas = new ArrayList<>();
        Matcher vaga = VAGA.matcher(pt);
        StringBuilder regex = new StringBuilder("^");
        int fim = 0;
        while (vaga.find()) {
            regex.append(Pattern.quote(pt.substring(fim, vaga.start()))).append("([\\s\\S]*?)");
            vagas.add(Integer.parseInt(vaga.group(1)));
            fim = vaga.end();
        }
        regex.append(Pattern.quote(pt.substring(fim))).append("$");
        int[] indices = new int[vagas.size()];
        for (int i = 0; i < indices.length; i++) {
            indices[i] = vagas.get(i);
        }
        return new Molde(Pattern.compile(regex.toString()), indices, destino, pt.replaceAll("\\{\\d\\}", "").length());
    }
}
