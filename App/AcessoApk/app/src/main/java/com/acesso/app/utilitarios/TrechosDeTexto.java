package com.acesso.app.utilitarios;

import com.acesso.app.modelos.Mencao;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Marcações ("@Nome") e hashtags ("#tag") no texto de publicações e comentários, com as mesmas regras do Site
 * (Frontend/src/lib/mencoes.ts e hashtags.ts). O texto é puro; a lista de marcações diz quais "@Nome" são links.
 */
public final class TrechosDeTexto {

    /** Quantos perfis uma publicação ou comentário pode marcar (o servidor aplica o mesmo limite). */
    public static final int MAXIMO_DE_MENCOES = 10;

    private static final Pattern MENCAO_EM_DIGITACAO = Pattern.compile("(?:^|[\\s(])@([^@\\n]{0,60})$");
    private static final Pattern HASHTAG = Pattern.compile(
            "(^|[^\\p{L}\\p{N}_&/#])#([\\p{L}\\p{N}_]{1,50})(?![\\p{L}\\p{N}_])");

    private TrechosDeTexto() {
    }

    /** Um pedaço do texto: comum, uma marcação (com o id do perfil) ou uma hashtag (com a tag, sem o "#"). */
    public static final class Trecho {
        public final String texto;
        public final String usuarioId;
        public final String tag;

        Trecho(String texto, String usuarioId, String tag) {
            this.texto = texto;
            this.usuarioId = usuarioId;
            this.tag = tag;
        }

        public boolean ehMencao() {
            return usuarioId != null;
        }

        public boolean ehHashtag() {
            return tag != null;
        }
    }

    /** O "@abc" que a pessoa digita, olhando só até o cursor. */
    public static final class EmDigitacao {
        /** Posição do "@". */
        public final int inicio;
        /** O que veio depois do "@". */
        public final String termo;

        EmDigitacao(int inicio, String termo) {
            this.inicio = inicio;
            this.termo = termo;
        }
    }

    /**
     * O "@abc" sendo digitado: o "@" abre a palavra (começo, depois de espaço, quebra de linha ou "("), e nomes
     * têm espaço, então o termo vai até 60 caracteres, sem outro "@" nem quebra de linha. Um "@Nome" completo já
     * escolhido não é busca nova. {@code null} quando não há marcação sendo digitada.
     */
    public static EmDigitacao mencaoEmDigitacao(String texto, int cursor, List<Mencao> mencoes) {
        if (texto == null || cursor < 0 || cursor > texto.length()) {
            return null;
        }
        Matcher achado = MENCAO_EM_DIGITACAO.matcher(texto.substring(0, cursor));
        if (!achado.find()) {
            return null;
        }
        String termo = achado.group(1);
        if (termo.startsWith(" ")) {
            return null; // arroba solta
        }
        if (mencoes != null) {
            for (Mencao mencao : mencoes) {
                if (termo.equals(mencao.nome) || termo.startsWith(mencao.nome + " ")) {
                    return null;
                }
            }
        }
        return new EmDigitacao(cursor - termo.length() - 1, termo);
    }

    /** Troca o "@abc" digitado por "@Nome " e devolve o texto novo; a nova posição do cursor é {@code inicio + 1 + nome.length() + 1}. */
    public static String inserirMencao(String texto, int inicio, int cursor, String nome) {
        String inserido = "@" + nome + " ";
        String resto = texto.substring(cursor);
        if (resto.startsWith(" ")) {
            resto = resto.substring(1);
        }
        return texto.substring(0, inicio) + inserido + resto;
    }

    /** Só as marcações cujo "@Nome" continua no texto: quem apagou o nome perde o link. */
    public static List<Mencao> mencoesPresentes(String texto, List<Mencao> mencoes) {
        List<Mencao> presentes = new ArrayList<>();
        for (Mencao mencao : mencoes) {
            if (texto.contains("@" + mencao.nome)) {
                presentes.add(mencao);
            }
        }
        return presentes;
    }

    /** Acrescenta (ou troca) a marcação do mesmo perfil, respeitando o limite. */
    public static List<Mencao> adicionarMencao(List<Mencao> mencoes, Mencao nova) {
        List<Mencao> resultado = new ArrayList<>();
        for (Mencao existente : mencoes) {
            if (!existente.usuarioId.equals(nova.usuarioId)) {
                resultado.add(existente);
            }
        }
        resultado.add(nova);
        while (resultado.size() > MAXIMO_DE_MENCOES) {
            resultado.remove(0);
        }
        return resultado;
    }

    /**
     * Divide o texto em trechos comuns, marcações e hashtags. "@Nome" só é link quando está na lista e é palavra
     * inteira ("@Ana" não pega o começo de "@Ananias" nem o fim de "email@Ana.com"); nomes mais longos ganham dos
     * mais curtos que estão dentro deles. Hashtag: "#" mais letras, números ou "_", começando uma palavra e com ao
     * menos uma letra ("#1" é número).
     */
    public static List<Trecho> dividir(String texto, List<Mencao> mencoes) {
        List<Trecho> trechos = new ArrayList<>();
        if (texto == null || texto.isEmpty()) {
            trechos.add(new Trecho(texto == null ? "" : texto, null, null));
            return trechos;
        }
        List<int[]> achadas = new ArrayList<>(); // inicio, fim, indice da mencao
        List<Mencao> lista = mencoes == null ? new ArrayList<>() : new ArrayList<>(mencoes);
        List<Integer> ordem = new ArrayList<>();
        for (int i = 0; i < lista.size(); i++) {
            ordem.add(i);
        }
        Collections.sort(ordem, Comparator.comparingInt((Integer i) -> lista.get(i).nome.length()).reversed());
        for (int indice : ordem) {
            String marca = "@" + lista.get(indice).nome;
            int de = 0;
            while (true) {
                int inicio = texto.indexOf(marca, de);
                if (inicio == -1) {
                    break;
                }
                int fim = inicio + marca.length();
                de = fim;
                boolean letraAntes = inicio > 0 && Character.isLetterOrDigit(texto.codePointBefore(inicio));
                boolean letraDepois = fim < texto.length() && Character.isLetterOrDigit(texto.codePointAt(fim));
                if (letraAntes || letraDepois || sobrepoe(achadas, inicio, fim)) {
                    continue;
                }
                achadas.add(new int[]{inicio, fim, indice});
            }
        }
        Collections.sort(achadas, Comparator.comparingInt(a -> a[0]));

        int cursor = 0;
        for (int[] a : achadas) {
            if (a[0] > cursor) {
                acrescentarComHashtags(trechos, texto.substring(cursor, a[0]));
            }
            trechos.add(new Trecho(texto.substring(a[0], a[1]), lista.get(a[2]).usuarioId, null));
            cursor = a[1];
        }
        if (cursor < texto.length()) {
            acrescentarComHashtags(trechos, texto.substring(cursor));
        }
        return trechos;
    }

    private static boolean sobrepoe(List<int[]> achadas, int inicio, int fim) {
        for (int[] a : achadas) {
            if (inicio < a[1] && fim > a[0]) {
                return true;
            }
        }
        return false;
    }

    private static void acrescentarComHashtags(List<Trecho> trechos, String texto) {
        int cursor = 0;
        Matcher achado = HASHTAG.matcher(texto);
        while (achado.find()) {
            String tag = achado.group(2);
            if (!temLetra(tag)) {
                continue;
            }
            int inicio = achado.start() + achado.group(1).length();
            if (inicio > cursor) {
                trechos.add(new Trecho(texto.substring(cursor, inicio), null, null));
            }
            trechos.add(new Trecho("#" + tag, null, tag));
            cursor = inicio + tag.length() + 1;
        }
        if (cursor < texto.length()) {
            trechos.add(new Trecho(texto.substring(cursor), null, null));
        }
    }

    private static boolean temLetra(String tag) {
        for (int i = 0; i < tag.length(); i++) {
            if (Character.isLetter(tag.charAt(i))) {
                return true;
            }
        }
        return false;
    }
}
