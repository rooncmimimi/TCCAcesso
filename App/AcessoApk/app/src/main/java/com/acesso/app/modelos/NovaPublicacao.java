package com.acesso.app.modelos;

import java.util.ArrayList;
import java.util.List;

/**
 * Uma publicação a enviar (POST /api/postagens, multipart): texto, até 4 fotos ou vídeos com a descrição
 * acessível de cada um e os perfis marcados com "@Nome".
 */
public class NovaPublicacao {

    /** Mesmos limites do site e do servidor (rota de postagens). */
    public static final int MAXIMO_DE_ANEXOS = 4;
    public static final int LIMITE_DA_DESCRICAO = 500;
    public static final long LIMITE_IMAGEM_BYTES = 5L * 1024 * 1024;
    public static final long LIMITE_VIDEO_BYTES = 50L * 1024 * 1024;

    /** Um arquivo já lido e pronto para enviar. */
    public static class Anexo {
        public final String nome;
        /** Ex.: image/jpeg, video/mp4. */
        public final String tipoMime;
        public final byte[] bytes;
        /** Texto alternativo escrito por quem publica (vazio = sem descrição). */
        public String descricao = "";

        public Anexo(String nome, String tipoMime, byte[] bytes) {
            this.nome = nome;
            this.tipoMime = tipoMime;
            this.bytes = bytes;
        }

        public boolean ehImagem() {
            return tipoMime != null && tipoMime.startsWith("image/");
        }

        public boolean ehVideo() {
            return tipoMime != null && tipoMime.startsWith("video/");
        }
    }

    public String conteudo = "";
    public final List<Anexo> anexos = new ArrayList<>();
    public List<Mencao> mencoes = new ArrayList<>();

    /** Fotos sem descrição (o site avisa antes de publicar; a pessoa decide). */
    public int imagensSemDescricao() {
        int total = 0;
        for (Anexo anexo : anexos) {
            if (anexo.ehImagem() && (anexo.descricao == null || anexo.descricao.trim().isEmpty())) {
                total++;
            }
        }
        return total;
    }
}
