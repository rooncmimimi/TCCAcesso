package com.acesso.app.utilitarios;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.acesso.app.R;
import com.acesso.app.modelos.Mencao;
import com.acesso.app.telas.TelaHashtag;
import com.acesso.app.telas.TelaPerfilUsuario;

import java.util.List;

/**
 * Texto de publicações e comentários com links: cada "@Nome" marcado abre o perfil e cada "#tag" abre as
 * publicações com aquela hashtag, os dois na cor do ACESSO e em negrito. O texto em si não muda.
 */
public final class TextoComLinks {

    private TextoComLinks() {
    }

    /** Mostra o texto no {@code view}, com os links ativos (toque; o leitor de tela os anuncia como links). */
    public static void aplicar(TextView view, String texto, List<Mencao> mencoes) {
        Context contexto = view.getContext();
        view.setText(montar(contexto, texto, mencoes));
        view.setMovementMethod(LinkMovementMethod.getInstance());
    }

    public static CharSequence montar(Context contexto, String texto, List<Mencao> mencoes) {
        SpannableStringBuilder construtor = new SpannableStringBuilder();
        int cor = contexto.getColor(R.color.acesso_primaria);
        for (TrechosDeTexto.Trecho trecho : TrechosDeTexto.dividir(texto, mencoes)) {
            int inicio = construtor.length();
            construtor.append(trecho.texto);
            if (trecho.ehMencao()) {
                construtor.setSpan(new Link(cor, v -> TelaPerfilUsuario.abrir(contexto, trecho.usuarioId)),
                        inicio, construtor.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (trecho.ehHashtag()) {
                construtor.setSpan(new Link(cor, v -> TelaHashtag.abrir(contexto, trecho.tag)),
                        inicio, construtor.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return construtor;
    }

    private static final class Link extends ClickableSpan {
        private final int cor;
        private final View.OnClickListener aoClicar;

        Link(int cor, View.OnClickListener aoClicar) {
            this.cor = cor;
            this.aoClicar = aoClicar;
        }

        @Override
        public void onClick(@NonNull View view) {
            aoClicar.onClick(view);
        }

        @Override
        public void updateDrawState(@NonNull TextPaint tinta) {
            tinta.setColor(cor);
            tinta.setFakeBoldText(true);
            tinta.setUnderlineText(false);
        }
    }
}
