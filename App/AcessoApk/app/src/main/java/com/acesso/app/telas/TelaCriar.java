package com.acesso.app.telas;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.acesso.app.databinding.TelaCriarBinding;
import com.acesso.app.fragmentos.FragmentoCriar;
import com.acesso.app.R;
import com.acesso.app.utilitarios.MargensSistema;

/**
 * Nova publicação (pessoa e empresa) ou nova vaga (só empresa). Não é mais uma aba da barra de baixo: abre por cima
 * da área logada, pelo "Escrever publicação" do Início e pelo "Publicar nova vaga" do Painel. Quando algo é publicado
 * devolve {@code RESULT_OK}, para a tela de baixo buscar o feed e as vagas de novo.
 */
public class TelaCriar extends TelaAutenticada {

    private static final String EXTRA_VAGA = "vaga";

    public static Intent intencao(Context contexto, boolean vaga) {
        return new Intent(contexto, TelaCriar.class).putExtra(EXTRA_VAGA, vaga);
    }

    @Override
    protected void onCreate(Bundle estadoSalvo) {
        super.onCreate(estadoSalvo);
        if (!sessaoValida()) {
            return;
        }
        TelaCriarBinding componentes = TelaCriarBinding.inflate(getLayoutInflater());
        setContentView(componentes.getRoot());
        MargensSistema.aplicar(this, componentes.getRoot());
        componentes.barraSuperior.setNavigationOnClickListener(v -> finish());
        if (estadoSalvo == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.containerCriar, FragmentoCriar.novaInstancia(getIntent().getBooleanExtra(EXTRA_VAGA, false)))
                    .commit();
        }
    }
}
