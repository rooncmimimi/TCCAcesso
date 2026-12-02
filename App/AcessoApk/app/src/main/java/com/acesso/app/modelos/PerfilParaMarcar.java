package com.acesso.app.modelos;

/** Perfil sugerido a quem digita "@" (GET /api/busca/mencoes): só campos públicos. */
public class PerfilParaMarcar {

    public String id;
    public String nome;
    /** "empresa" ou "candidato". */
    public String tipoUsuario;
    /** Setor da empresa ou título profissional da pessoa, para distinguir nomes parecidos. */
    public String detalhe;
}
