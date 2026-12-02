package com.acesso.app.utilitarios;

import android.content.Context;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.acesso.app.R;
import com.acesso.app.databinding.DialogoCompartilharBinding;
import com.acesso.app.repositorios.FabricaRepositorios;
import com.acesso.app.repositorios.RetornoRepositorio;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Compartilhar uma publicação no próprio perfil, com um comentário opcional (como o botão Compartilhar do site).
 * O resultado é avisado por um Toast (o leitor de tela lê) e, quando dá certo, {@code aoConcluir} roda.
 */
public final class DialogoCompartilhar {

    public static final int LIMITE_COMENTARIO = 500;

    private DialogoCompartilhar() {
    }

    public static void mostrar(Context contexto, String publicacaoId, Runnable aoConcluir) {
        if (publicacaoId == null) {
            return;
        }
        DialogoCompartilharBinding dialogo = DialogoCompartilharBinding.inflate(android.view.LayoutInflater.from(contexto));
        AlertDialog alerta = new MaterialAlertDialogBuilder(contexto)
                .setTitle(R.string.compartilhar_titulo)
                .setView(dialogo.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.compartilhar_enviar, null)
                .create();
        alerta.show();
        // O botão é ligado depois de show() para o diálogo não fechar quando o comentário é grande demais.
        View enviar = alerta.getButton(AlertDialog.BUTTON_POSITIVE);
        enviar.setOnClickListener(v -> {
            String comentario = String.valueOf(dialogo.entradaComentario.getText()).trim();
            if (comentario.length() > LIMITE_COMENTARIO) {
                dialogo.campoComentario.setError(contexto.getString(R.string.compartilhar_comentario_longo));
                return;
            }
            dialogo.campoComentario.setError(null);
            enviar.setEnabled(false);
            FabricaRepositorios.conteudo(contexto).compartilhar(new GerenciadorSessao(contexto).obter(),
                    publicacaoId, comentario.isEmpty() ? null : comentario, new RetornoRepositorio<Void>() {
                        @Override
                        public void aoConcluir(Void resultado) {
                            alerta.dismiss();
                            Toast.makeText(contexto, R.string.compartilhar_feito, Toast.LENGTH_SHORT).show();
                            if (aoConcluir != null) {
                                aoConcluir.run();
                            }
                        }

                        @Override
                        public void aoFalhar(String mensagem) {
                            enviar.setEnabled(true);
                            dialogo.campoComentario.setError(mensagem);
                        }
                    });
        });
    }
}
