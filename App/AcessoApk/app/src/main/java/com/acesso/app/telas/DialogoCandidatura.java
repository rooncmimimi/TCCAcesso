package com.acesso.app.telas;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;

import com.acesso.app.R;
import com.acesso.app.databinding.DialogoCandidaturaBinding;
import com.acesso.app.modelos.EscolhaDeCompartilhamento;
import com.acesso.app.modelos.OpcoesDeCompartilhamento;
import com.acesso.app.modelos.PreviaDaCandidatura;
import com.acesso.app.utilitarios.Frases;
import com.acesso.app.utilitarios.Rotulos;
import com.acesso.app.utilitarios.TextoDaPrevia;
import com.acesso.app.viewmodels.EstadoConteudo;
import com.acesso.app.viewmodels.ViewModelVaga;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * "Candidatar-se": apresentação (opcional) e, como no site, o que a pessoa escolhe compartilhar sobre
 * acessibilidade. Nada é compartilhado sem a escolha dela; a prévia mostra o que a empresa receberia (o servidor
 * monta o conteúdo a partir do perfil) e, havendo escolha, a pessoa confirma a autorização antes de enviar.
 */
final class DialogoCandidatura {

    private final AppCompatActivity tela;
    private final ViewModelVaga viewModel;
    private final DialogoCandidaturaBinding componentes;
    private final List<CompoundButton> caixasDeAdaptacao = new ArrayList<>();
    private final List<String> chavesDeAdaptacao = new ArrayList<>();
    private MaterialCheckBox caixaCanaisPreferidos;
    private MaterialCheckBox caixaCanaisAEvitar;
    private MaterialCheckBox caixaHorario;
    private MaterialCheckBox caixaDeficiencia;
    private MaterialCheckBox caixaObservacaoAdaptacao;
    private MaterialCheckBox caixaObservacaoComunicacao;

    private DialogoCandidatura(AppCompatActivity tela, ViewModelVaga viewModel) {
        this.tela = tela;
        this.viewModel = viewModel;
        this.componentes = DialogoCandidaturaBinding.inflate(LayoutInflater.from(tela));
    }

    static void mostrar(AppCompatActivity tela, ViewModelVaga viewModel) {
        new DialogoCandidatura(tela, viewModel).abrir();
    }

    private void abrir() {
        AlertDialog dialogo = new MaterialAlertDialogBuilder(tela)
                .setTitle(R.string.vaga_candidatura_dialogo_titulo)
                .setMessage(R.string.vaga_candidatura_dialogo_texto)
                .setView(componentes.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.vaga_candidatura_confirmar, null)
                .create();

        Observer<EstadoConteudo<OpcoesDeCompartilhamento>> observarOpcoes = this::mostrarOpcoes;
        Observer<EstadoConteudo<PreviaDaCandidatura>> observarPrevia = this::mostrarPrevia;
        viewModel.getOpcoes().observe(tela, observarOpcoes);
        viewModel.getPrevia().observe(tela, observarPrevia);
        dialogo.setOnDismissListener(d -> {
            viewModel.getOpcoes().removeObserver(observarOpcoes);
            viewModel.getPrevia().removeObserver(observarPrevia);
        });

        dialogo.show();
        // Sem fechar sozinho: se faltar a confirmação da autorização, o diálogo continua aberto.
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> aoConfirmar(dialogo));
        componentes.botaoPrevia.setOnClickListener(v -> viewModel.pedirPrevia(escolha()));
        viewModel.carregarOpcoes();
    }

    private void aoConfirmar(AlertDialog dialogo) {
        EscolhaDeCompartilhamento escolha = escolha();
        boolean aceita = componentes.caixaAutorizo.isChecked();
        if (escolha.temAlgo() && !aceita) {
            componentes.erroAutorizo.setVisibility(View.VISIBLE);
            componentes.caixaAutorizo.requestFocus();
            return;
        }
        dialogo.dismiss();
        viewModel.candidatar(String.valueOf(componentes.entradaApresentacao.getText()).trim(), escolha, aceita,
                tela.getString(R.string.vaga_candidatura_sucesso));
    }

    private void mostrarOpcoes(EstadoConteudo<OpcoesDeCompartilhamento> estado) {
        if (estado == null) {
            return;
        }
        if (estado.carregando) {
            status(tela.getString(R.string.cand_carregando_opcoes));
            return;
        }
        if (estado.dados == null) {
            status(tela.getString(R.string.cand_erro_opcoes));
            return;
        }
        if (estado.dados.estaVazia()) {
            status(tela.getString(R.string.cand_sem_opcoes));
            return;
        }
        componentes.statusOpcoes.setVisibility(View.GONE);
        montarCaixas(estado.dados);
    }

    private void status(String texto) {
        componentes.statusOpcoes.setText(texto);
        componentes.statusOpcoes.setVisibility(View.VISIBLE);
    }

    /** Uma caixa por adaptação registrada e uma por tipo de informação que a pessoa tem; tudo desmarcado. */
    private void montarCaixas(OpcoesDeCompartilhamento opcoes) {
        LinearLayout lista = componentes.listaOpcoes;
        if (lista.getChildCount() > 0) {
            return; // já montadas (o observador pode ser chamado de novo ao girar a tela)
        }
        for (String chave : opcoes.adaptacoes) {
            int recurso = Rotulos.adaptacao(chave);
            String rotulo = recurso != 0 ? tela.getString(recurso) : Frases.t(chave);
            MaterialCheckBox caixa = novaCaixa(rotulo);
            caixasDeAdaptacao.add(caixa);
            chavesDeAdaptacao.add(chave);
        }
        if (opcoes.temCanaisPreferidos) {
            caixaCanaisPreferidos = novaCaixa(tela.getString(R.string.cand_opcao_canais_preferidos));
        }
        if (opcoes.temCanaisAEvitar) {
            caixaCanaisAEvitar = novaCaixa(tela.getString(R.string.cand_opcao_canais_evitar));
        }
        if (opcoes.temMelhorHorario) {
            caixaHorario = novaCaixa(tela.getString(R.string.cand_opcao_horario));
        }
        if (!opcoes.deficiencias.isEmpty()) {
            caixaDeficiencia = novaCaixa(tela.getString(R.string.cand_opcao_deficiencia,
                    String.join(", ", opcoes.deficiencias)));
        }
        if (opcoes.temObservacaoDeAdaptacao) {
            caixaObservacaoAdaptacao = novaCaixa(tela.getString(R.string.cand_opcao_obs_adaptacao));
        }
        if (opcoes.temObservacaoDeComunicacao) {
            caixaObservacaoComunicacao = novaCaixa(tela.getString(R.string.cand_opcao_obs_comunicacao));
        }
        componentes.campoOutraNecessidade.setVisibility(View.VISIBLE);
        componentes.botaoPrevia.setVisibility(View.VISIBLE);
        componentes.entradaOutraNecessidade.addTextChangedListener(new com.acesso.app.utilitarios.SimplesObservadorDeTexto(this::atualizarAutorizacao));
        atualizarAutorizacao();
    }

    private MaterialCheckBox novaCaixa(String rotulo) {
        MaterialCheckBox caixa = new MaterialCheckBox(tela);
        caixa.setText(rotulo);
        // Alvo de toque de 48dp, o mínimo recomendado.
        caixa.setMinHeight(Math.round(48 * tela.getResources().getDisplayMetrics().density));
        caixa.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        caixa.setOnCheckedChangeListener((botao, marcado) -> {
            componentes.textoPrevia.setVisibility(View.GONE); // a prévia antiga já não vale
            atualizarAutorizacao();
        });
        componentes.listaOpcoes.addView(caixa);
        return caixa;
    }

    /** A confirmação da autorização só aparece quando há o que autorizar. */
    private void atualizarAutorizacao() {
        boolean temAlgo = escolha().temAlgo();
        componentes.caixaAutorizo.setVisibility(temAlgo ? View.VISIBLE : View.GONE);
        if (!temAlgo) {
            componentes.caixaAutorizo.setChecked(false);
            componentes.erroAutorizo.setVisibility(View.GONE);
        }
    }

    EscolhaDeCompartilhamento escolha() {
        EscolhaDeCompartilhamento escolha = new EscolhaDeCompartilhamento();
        for (int i = 0; i < caixasDeAdaptacao.size(); i++) {
            if (caixasDeAdaptacao.get(i).isChecked()) {
                escolha.adaptacoes.add(chavesDeAdaptacao.get(i));
            }
        }
        escolha.canaisPreferidos = marcada(caixaCanaisPreferidos);
        escolha.canaisAEvitar = marcada(caixaCanaisAEvitar);
        escolha.melhorHorario = marcada(caixaHorario);
        escolha.deficiencia = marcada(caixaDeficiencia);
        escolha.observacaoDeAdaptacao = marcada(caixaObservacaoAdaptacao);
        escolha.observacaoDeComunicacao = marcada(caixaObservacaoComunicacao);
        escolha.outra = String.valueOf(componentes.entradaOutraNecessidade.getText());
        return escolha;
    }

    private static boolean marcada(MaterialCheckBox caixa) {
        return caixa != null && caixa.isChecked();
    }

    private void mostrarPrevia(EstadoConteudo<PreviaDaCandidatura> estado) {
        if (estado == null) {
            return;
        }
        componentes.textoPrevia.setVisibility(View.VISIBLE);
        if (estado.carregando) {
            componentes.textoPrevia.setText(R.string.cand_previa_carregando);
        } else if (estado.dados != null) {
            componentes.textoPrevia.setText(TextoDaPrevia.montar(tela, estado.dados));
        } else {
            componentes.textoPrevia.setText(Frases.t(estado.mensagem));
        }
    }
}
