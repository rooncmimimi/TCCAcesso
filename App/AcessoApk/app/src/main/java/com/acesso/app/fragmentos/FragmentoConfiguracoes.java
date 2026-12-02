package com.acesso.app.fragmentos;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.acesso.app.R;
import com.acesso.app.databinding.FragmentoConfiguracoesBinding;
import com.acesso.app.modelos.SessaoUsuario;
import com.acesso.app.telas.TelaAcessibilidade;
import com.acesso.app.telas.TelaCadastro;
import com.acesso.app.telas.TelaCandidaturas;
import com.acesso.app.telas.TelaConversas;
import com.acesso.app.telas.TelaEditarPerfil;
import com.acesso.app.telas.TelaTermos;
import com.acesso.app.utilitarios.AtalhosSistema;
import com.acesso.app.utilitarios.DialogoDeIdioma;
import com.acesso.app.utilitarios.MensagemStatus;
import com.acesso.app.viewmodels.ViewModelSessao;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Aba Configurações: atalhos da conta (candidaturas, mensagens, editar perfil, cadastrar empresa e sair) e do app
 * (acessibilidade do celular, idioma, termos e privacidade, fale conosco).
 */
public class FragmentoConfiguracoes extends Fragment {

    private FragmentoConfiguracoesBinding componentes;
    private ViewModelSessao viewModelSessao;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup container,
                             @Nullable Bundle estadoSalvo) {
        componentes = FragmentoConfiguracoesBinding.inflate(inflador, container, false);
        // Mesmo ViewModel da TelaPrincipal: ao sair, é ela quem leva à apresentação.
        viewModelSessao = new ViewModelProvider(requireActivity()).get(ViewModelSessao.class);

        SessaoUsuario sessao = viewModelSessao.getSessao().getValue();
        // Candidaturas são da pessoa candidata; a empresa acompanha as recebidas no Painel.
        componentes.botaoCandidaturas.setVisibility(sessao != null && sessao.ehEmpresa() ? View.GONE : View.VISIBLE);
        componentes.botaoCandidaturas.setOnClickListener(v -> TelaCandidaturas.abrir(requireContext()));
        // A conta de empresa nasce de uma conta de pessoa (regra da API): o atalho fica na conta da pessoa.
        componentes.botaoCadastrarEmpresa.setVisibility(viewModelSessao.podeCadastrarEmpresa(sessao) ? View.VISIBLE : View.GONE);
        componentes.botaoCadastrarEmpresa.setOnClickListener(v ->
                startActivity(TelaCadastro.intencaoParaEmpresa(requireContext())));
        componentes.botaoMensagens.setOnClickListener(v -> TelaConversas.abrir(requireContext()));
        componentes.botaoEditarPerfil.setOnClickListener(v -> TelaEditarPerfil.abrir(requireContext()));
        componentes.botaoSair.setOnClickListener(v -> confirmarSaida());
        componentes.botaoAcessibilidade.setOnClickListener(v -> TelaAcessibilidade.abrir(requireContext()));
        componentes.botaoIdioma.setOnClickListener(v -> DialogoDeIdioma.mostrar(requireActivity()));
        componentes.botaoTermos.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), TelaTermos.class)));
        componentes.botaoFaleConosco.setOnClickListener(v -> {
            if (!AtalhosSistema.escreverParaEquipe(requireContext())) {
                MensagemStatus.mostrarAviso(componentes.mensagemStatus, getString(R.string.sem_app_email));
            }
        });
        return componentes.getRoot();
    }

    private void confirmarSaida() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.sair_confirmar_titulo)
                .setMessage(R.string.sair_confirmar_mensagem)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.acao_sair, (dialogo, botao) -> viewModelSessao.sair())
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        componentes = null;
    }
}
