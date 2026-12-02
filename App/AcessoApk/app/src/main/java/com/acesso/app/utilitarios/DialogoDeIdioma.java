package com.acesso.app.utilitarios;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.acesso.app.R;
import com.acesso.app.telas.TelaApresentacao;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Escolha do idioma do app: seguir o aparelho, português, inglês ou espanhol. Depois da escolha o app abre do zero
 * (as listas carregadas ficam no idioma antigo se só a tela for recriada).
 */
public final class DialogoDeIdioma {

    private static final String[] VALORES = {"", "pt", "en", "es"};

    private DialogoDeIdioma() {
    }

    public static void mostrar(Activity tela) {
        String[] opcoes = {
                tela.getString(R.string.idioma_do_aparelho),
                tela.getString(R.string.idioma_portugues),
                tela.getString(R.string.idioma_ingles),
                tela.getString(R.string.idioma_espanhol)};
        String fixado = IdiomaDoApp.fixado();
        int marcado = 0;
        for (int i = 0; i < VALORES.length; i++) {
            if (VALORES[i].equals(fixado)) {
                marcado = i;
            }
        }
        new MaterialAlertDialogBuilder(tela)
                .setTitle(R.string.idioma_titulo)
                .setSingleChoiceItems(opcoes, marcado, (dialogo, posicao) -> {
                    dialogo.dismiss();
                    if (!VALORES[posicao].equals(fixado)) {
                        IdiomaDoApp.escolher(VALORES[posicao]);
                        reabrir(tela);
                    }
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    /** Recomeça pelo ponto de entrada: ele decide entre apresentação, login e área logada, já no idioma novo. */
    private static void reabrir(Context contexto) {
        Intent inicio = new Intent(contexto, TelaApresentacao.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        contexto.startActivity(inicio);
    }
}
