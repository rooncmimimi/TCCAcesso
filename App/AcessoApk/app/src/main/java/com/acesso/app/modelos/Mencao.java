package com.acesso.app.modelos;

/**
 * Perfil marcado com "@Nome" numa publicação ou comentário. O texto guarda "@Nome"; isto diz de quem é. O
 * {@code nome} é o escrito no texto no momento da marcação.
 */
public class Mencao {

    public final String usuarioId;
    public final String nome;

    public Mencao(String usuarioId, String nome) {
        this.usuarioId = usuarioId;
        this.nome = nome;
    }
}
