package com.acesso.app.modelos;

import java.util.ArrayList;
import java.util.List;

/**
 * "O que a empresa receberia" (POST /api/vagas/:id/candidaturas/previa): tudo o que vai para a empresa se a
 * pessoa se candidatar agora com esta escolha, sem enviar nada. A prévia e a candidatura usam a mesma função
 * no servidor, então o que se vê aqui é exatamente o que é enviado.
 */
public class PreviaDaCandidatura {

    public String empresa;
    public String tituloDaVaga;
    public String nome;
    public String email;
    public String tituloProfissional;
    public String cidade;
    public String estado;
    /** Chaves das adaptações que seriam compartilhadas. */
    public final List<String> adaptacoes = new ArrayList<>();
    public final List<String> deficiencias = new ArrayList<>();
    public boolean canaisPreferidos;
    public boolean canaisAEvitar;
    public boolean melhorHorario;
    public boolean observacaoDeAdaptacao;
    public boolean observacaoDeComunicacao;
    public String outra;
    /** O que nunca vai para a empresa (textos do servidor, em português). */
    public final List<String> naoCompartilhado = new ArrayList<>();
}
