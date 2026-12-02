package com.acesso.app.modelos;

/**
 * Um item da linha do tempo de um perfil (GET /api/postagens/usuario/:id/linha-do-tempo): uma publicação da própria
 * pessoa ou uma publicação que ela compartilhou, intercaladas por data. {@code publicacao} é sempre a publicação a
 * mostrar (a própria ou a original, no compartilhamento).
 */
public class ItemLinhaDoTempo {

    public boolean compartilhamento;
    /** Texto pronto para exibir, ex.: "há 2 horas" (quando foi publicada ou compartilhada). */
    public String quando;
    /** O que a pessoa escreveu ao compartilhar (só compartilhamento; pode ser vazio). */
    public String comentario;
    public Publicacao publicacao;
}
