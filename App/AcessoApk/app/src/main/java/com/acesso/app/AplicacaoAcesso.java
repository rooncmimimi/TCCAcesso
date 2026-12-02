package com.acesso.app;

import android.app.Application;

import com.acesso.app.utilitarios.IdiomaDoApp;

/** Ponto de entrada do processo: põe as mensagens do código no mesmo idioma das telas. */
public class AplicacaoAcesso extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        IdiomaDoApp.sincronizarFrases();
    }
}
