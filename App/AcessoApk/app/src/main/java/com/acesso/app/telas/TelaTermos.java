package com.acesso.app.telas;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.acesso.app.BuildConfig;
import com.acesso.app.R;
import com.acesso.app.databinding.TelaTermosBinding;
import com.acesso.app.utilitarios.MargensSistema;

/**
 * Os Termos de Uso e o Aviso de Privacidade são os do Site, abertos no navegador. Assim a pessoa lê
 * sempre o texto vigente, o mesmo cuja versão o cadastro grava ({@code BuildConfig.VERSAO_TERMOS}); um
 * texto copiado para dentro do app ficaria desatualizado e a versão registrada não corresponderia ao
 * que foi mostrado.
 */
public class TelaTermos extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle estadoSalvo) {
        super.onCreate(estadoSalvo);
        TelaTermosBinding componentes = TelaTermosBinding.inflate(getLayoutInflater());
        setContentView(componentes.getRoot());
        MargensSistema.aplicar(this, componentes.getRoot());
        componentes.barraSuperior.setNavigationOnClickListener(v -> finish());
        componentes.botaoAbrirTermos.setOnClickListener(v -> abrir("/termos"));
        componentes.botaoAbrirPrivacidade.setOnClickListener(v -> abrir("/privacidade"));
    }

    /** Endereço de uma página do Site: o endereço base sem a barra final, mais o caminho. */
    static String enderecoNoSite(String base, String caminho) {
        String semBarra = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        return semBarra + caminho;
    }

    private void abrir(String caminho) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(enderecoNoSite(BuildConfig.URL_SITE, caminho))));
        } catch (ActivityNotFoundException semNavegador) {
            Toast.makeText(this, R.string.termos_sem_navegador, Toast.LENGTH_LONG).show();
        }
    }
}
