package com.acesso.app.utilitarios;

import android.text.Editable;
import android.text.TextWatcher;

/** TextWatcher que só avisa "o texto mudou", sem os três métodos. */
public final class SimplesObservadorDeTexto implements TextWatcher {

    private final Runnable aoMudar;

    public SimplesObservadorDeTexto(Runnable aoMudar) {
        this.aoMudar = aoMudar;
    }

    @Override
    public void beforeTextChanged(CharSequence texto, int inicio, int contagem, int depois) {
    }

    @Override
    public void onTextChanged(CharSequence texto, int inicio, int antes, int contagem) {
    }

    @Override
    public void afterTextChanged(Editable texto) {
        aoMudar.run();
    }
}
