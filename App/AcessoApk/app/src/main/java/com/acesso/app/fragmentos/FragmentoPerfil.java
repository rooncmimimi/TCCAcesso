package com.acesso.app.fragmentos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.acesso.app.R;
import com.acesso.app.databinding.FragmentoPerfilBinding;
import com.acesso.app.modelos.PerfilConta;
import com.acesso.app.modelos.SessaoUsuario;
import com.acesso.app.telas.TelaEditarPerfil;
import com.acesso.app.telas.TelaVaga;
import com.acesso.app.utilitarios.ExibidorEstado;
import com.acesso.app.utilitarios.ExibidorLinhaDoTempo;
import com.acesso.app.utilitarios.ExibidorPerfil;
import com.acesso.app.utilitarios.MensagemStatus;
import com.acesso.app.viewmodels.EstadoConteudo;
import com.acesso.app.viewmodels.ViewModelLinhaDoTempo;
import com.acesso.app.viewmodels.ViewModelPerfil;
import com.acesso.app.viewmodels.ViewModelSessao;

/**
 * Aba Perfil: o seu perfil (cabeçalho e seções profissionais, como o perfil do site), o botão de editar e a linha
 * do tempo com as suas publicações e os seus compartilhamentos. Os atalhos da conta e do app (candidaturas,
 * mensagens, idioma, termos, sair...) ficam na aba Configurações. Enquanto o servidor não responde, mostra o que
 * está na sessão.
 */
public class FragmentoPerfil extends Fragment {

    private FragmentoPerfilBinding componentes;
    private ViewModelSessao viewModelSessao;
    private ViewModelPerfil viewModelPerfil;
    private ViewModelLinhaDoTempo viewModelLinhaDoTempo;
    /** Dados da conta vindos do servidor; enquanto não chegam (ou se falhar), vale o que está na sessão. */
    private PerfilConta perfilServidor;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup container,
                             @Nullable Bundle estadoSalvo) {
        componentes = FragmentoPerfilBinding.inflate(inflador, container, false);
        viewModelSessao = new ViewModelProvider(requireActivity()).get(ViewModelSessao.class);
        viewModelSessao.getSessao().observe(getViewLifecycleOwner(), this::mostrarConta);
        viewModelPerfil = new ViewModelProvider(requireActivity()).get(ViewModelPerfil.class);
        viewModelPerfil.getPerfil().observe(getViewLifecycleOwner(), this::aoMudarPerfil);
        viewModelPerfil.carregar();

        SessaoUsuario sessao = viewModelSessao.getSessao().getValue();
        componentes.botaoEditarPerfil.setOnClickListener(v -> TelaEditarPerfil.abrir(requireContext()));
        viewModelPerfil.getResumo().observe(getViewLifecycleOwner(), resumo ->
                ExibidorPerfil.seguidores(componentes.cabecalho, resumo, sessao != null && sessao.ehEmpresa()));

        viewModelLinhaDoTempo = new ViewModelProvider(requireActivity()).get(ViewModelLinhaDoTempo.class);
        viewModelLinhaDoTempo.getItens().observe(getViewLifecycleOwner(), estado -> {
            componentes.listaLinhaDoTempo.removeAllViews();
            boolean vazio = estado != null && estado.dados != null && estado.dados.isEmpty();
            if (ExibidorEstado.mostrar(componentes.estadoLinhaDoTempo, estado, vazio,
                    getString(R.string.perfil_sem_publicacoes), viewModelLinhaDoTempo::carregar)) {
                ExibidorLinhaDoTempo.mostrar(requireContext(), getLayoutInflater(),
                        componentes.listaLinhaDoTempo, estado.dados, null, viewModelLinhaDoTempo::carregar);
            }
        });
        viewModelLinhaDoTempo.carregar();
        return componentes.getRoot();
    }

    /** Volta da edição do perfil (ou de outra tela): mostra o que foi alterado. */
    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            recarregar();
        }
    }

    /** A aba fica no FragmentManager: a cada volta a ela, busca de novo os dados da conta e a linha do tempo. */
    @Override
    public void onHiddenChanged(boolean oculto) {
        super.onHiddenChanged(oculto);
        if (!oculto) {
            recarregar();
        }
    }

    private void recarregar() {
        if (viewModelPerfil != null) {
            viewModelPerfil.carregar();
        }
        if (viewModelLinhaDoTempo != null) {
            viewModelLinhaDoTempo.carregar();
        }
    }

    private void aoMudarPerfil(EstadoConteudo<PerfilConta> estado) {
        if (estado == null) {
            perfilServidor = null;
        } else if (estado.dados != null) {
            perfilServidor = estado.dados;
            mostrarConta(viewModelSessao.getSessao().getValue());
        } else if (estado.mensagem != null && !estado.integracaoPendente()) {
            MensagemStatus.mostrarErro(componentes.mensagemStatus, estado.mensagem);
        }
    }

    private void mostrarConta(SessaoUsuario sessao) {
        if (sessao == null) {
            return;
        }
        String nomeBase = perfilServidor != null && perfilServidor.nome != null && !perfilServidor.nome.trim().isEmpty()
                ? perfilServidor.nome
                : sessao.getNome();
        String nome = nomeBase != null && !nomeBase.trim().isEmpty() ? nomeBase.trim() : sessao.getEmail();
        String statusEmpresa = perfilServidor != null && perfilServidor.statusEmpresa != null
                ? perfilServidor.statusEmpresa
                : sessao.getStatusEmpresa();
        ExibidorPerfil.cabecalho(componentes.cabecalho, nome,
                perfilServidor != null ? perfilServidor.detalhe : null,
                sessao.getEmail(), sessao.getTipoConta(), statusEmpresa);
        ExibidorPerfil.imagens(componentes.cabecalho, perfilServidor != null ? perfilServidor.fotoUrl : null,
                perfilServidor != null ? perfilServidor.capaUrl : null);
        ExibidorPerfil.seguidores(componentes.cabecalho, viewModelPerfil.getResumo().getValue(), sessao.ehEmpresa());
        if (perfilServidor != null) {
            perfilServidor.tipoConta = sessao.getTipoConta();
            ExibidorPerfil.secoes(componentes.secoes, perfilServidor, true, getLayoutInflater(),
                    vaga -> TelaVaga.abrir(requireContext(), vaga.id));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        componentes = null;
    }
}
