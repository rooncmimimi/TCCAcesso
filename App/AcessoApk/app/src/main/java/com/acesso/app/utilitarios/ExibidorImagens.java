package com.acesso.app.utilitarios;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.acesso.app.R;
import com.acesso.app.modelos.Publicacao;

import java.util.List;

/** As imagens anexadas a uma publicação; o texto alternativo é o que a pessoa escreveu ao publicar. */
public final class ExibidorImagens {

    private ExibidorImagens() {
    }

    public static void mostrar(Context contexto, LinearLayout lista, List<Publicacao.Anexo> anexos) {
        lista.removeAllViews();
        float densidade = contexto.getResources().getDisplayMetrics().density;
        int largura = contexto.getResources().getDisplayMetrics().widthPixels;
        for (Publicacao.Anexo anexo : anexos) {
            ImageView imagem = new ImageView(contexto);
            LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            parametros.topMargin = (int) (densidade * 12);
            imagem.setLayoutParams(parametros);
            imagem.setAdjustViewBounds(true);
            imagem.setScaleType(ImageView.ScaleType.FIT_CENTER);
            imagem.setMaxHeight((int) (densidade * 420));
            imagem.setBackgroundResource(R.color.acesso_fundo_secundario);
            boolean temDescricao = anexo.descricao != null && !anexo.descricao.trim().isEmpty();
            imagem.setContentDescription(temDescricao
                    ? contexto.getString(R.string.publicacao_imagem_com_descricao, anexo.descricao.trim())
                    : contexto.getString(R.string.publicacao_imagem_sem_descricao));
            imagem.setVisibility(View.GONE);
            CarregadorImagem.carregar(imagem, anexo.url, largura,
                    exibiu -> imagem.setVisibility(exibiu ? View.VISIBLE : View.GONE));
            lista.addView(imagem);
        }
    }
}
