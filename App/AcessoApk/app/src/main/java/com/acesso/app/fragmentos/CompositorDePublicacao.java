package com.acesso.app.fragmentos;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.acesso.app.R;
import com.acesso.app.databinding.FragmentoCriarBinding;
import com.acesso.app.databinding.ItemAnexoNovoBinding;
import com.acesso.app.modelos.Mencao;
import com.acesso.app.modelos.NovaPublicacao;
import com.acesso.app.modelos.PerfilParaMarcar;
import com.acesso.app.modelos.SessaoUsuario;
import com.acesso.app.repositorios.FabricaRepositorios;
import com.acesso.app.repositorios.RepositorioConteudo;
import com.acesso.app.repositorios.RetornoRepositorio;
import com.acesso.app.utilitarios.GerenciadorSessao;
import com.acesso.app.utilitarios.PreparadorImagem;
import com.acesso.app.utilitarios.SimplesObservadorDeTexto;
import com.acesso.app.utilitarios.TrechosDeTexto;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A parte "publicação" da aba Criar além do texto: fotos e vídeos com a descrição de cada um, e a marcação de
 * perfis ("@" abre a lista). Monta o {@link NovaPublicacao} que o ViewModel envia.
 */
final class CompositorDePublicacao {

    private static final int LADO_MAXIMO_FOTO = 1600;
    private static final long ESPERA_DA_BUSCA_MS = 250;

    private final Fragment fragmento;
    private final FragmentoCriarBinding componentes;
    private final RepositorioConteudo repositorio;
    private final GerenciadorSessao gerenciadorSessao;
    private final Handler principal = new Handler(Looper.getMainLooper());
    private final ExecutorService leitor = Executors.newSingleThreadExecutor();

    private final List<NovaPublicacao.Anexo> anexos = new ArrayList<>();
    private final List<View> itensDosAnexos = new ArrayList<>();
    private List<Mencao> mencoes = new ArrayList<>();
    private Runnable buscaPendente;
    /** Resposta atrasada de uma busca antiga não pode sobrepor a mais nova. */
    private int geracaoDaBusca;

    private final ActivityResultLauncher<String> escolherFoto;
    private final ActivityResultLauncher<String> escolherVideo;

    /**
     * Os seletores de arquivo são registrados pelo fragmento (no construtor dele): registrar com o fragmento já
     * iniciado, como acontece ao recriar a tela, não é permitido.
     */
    CompositorDePublicacao(Fragment fragmento, FragmentoCriarBinding componentes,
                           ActivityResultLauncher<String> escolherFoto, ActivityResultLauncher<String> escolherVideo) {
        this.fragmento = fragmento;
        this.componentes = componentes;
        this.gerenciadorSessao = new GerenciadorSessao(fragmento.requireContext());
        this.repositorio = FabricaRepositorios.conteudo(fragmento.requireContext());
        this.escolherFoto = escolherFoto;
        this.escolherVideo = escolherVideo;
    }

    /** Contrato dos dois seletores: vários arquivos de um tipo MIME. */
    static ActivityResultContracts.GetMultipleContents contratoDeSelecao() {
        return new ActivityResultContracts.GetMultipleContents();
    }

    /** Liga os botões e a busca de perfis. Chamar depois de inflar a tela. */
    void ligar() {
        componentes.botaoAdicionarFoto.setOnClickListener(v -> escolherFoto.launch("image/*"));
        componentes.botaoAdicionarVideo.setOnClickListener(v -> escolherVideo.launch("video/*"));
        componentes.entradaPublicacao.addTextChangedListener(new SimplesObservadorDeTexto(this::aoDigitar));
        componentes.entradaPublicacao.setOnClickListener(v -> aoDigitar());
    }

    void desligar() {
        principal.removeCallbacksAndMessages(null);
        leitor.shutdownNow();
    }

    /** O que será enviado: o texto, os anexos com as descrições digitadas e as marcações que continuam no texto. */
    NovaPublicacao montar(String conteudo) {
        NovaPublicacao publicacao = new NovaPublicacao();
        publicacao.conteudo = conteudo;
        for (int i = 0; i < anexos.size(); i++) {
            NovaPublicacao.Anexo anexo = anexos.get(i);
            EditText descricao = itensDosAnexos.get(i).findViewById(R.id.entradaDescricaoAnexo);
            anexo.descricao = String.valueOf(descricao.getText()).trim();
            publicacao.anexos.add(anexo);
        }
        publicacao.mencoes = TrechosDeTexto.mencoesPresentes(conteudo, mencoes);
        return publicacao;
    }

    /** Depois de publicar: limpa anexos, marcações e sugestões. */
    void limpar() {
        anexos.clear();
        itensDosAnexos.clear();
        componentes.listaAnexos.removeAllViews();
        mencoes = new ArrayList<>();
        esconderSugestoes();
        componentes.avisoAnexo.setVisibility(View.GONE);
    }

    // ---------------------------------------------------------------------------------------------
    // Fotos e vídeos

    void adicionar(List<Uri> uris, boolean foto) {
        if (uris == null) {
            return;
        }
        for (Uri uri : uris) {
            if (anexos.size() + pendentes >= NovaPublicacao.MAXIMO_DE_ANEXOS) {
                aviso(fragmento.getString(R.string.criar_anexos_limite, NovaPublicacao.MAXIMO_DE_ANEXOS));
                break;
            }
            pendentes++;
            aviso(fragmento.getString(R.string.criar_anexo_lendo));
            ContentResolver resolvedor = fragmento.requireContext().getContentResolver();
            String nome = nomeDe(resolvedor, uri);
            leitor.execute(() -> {
                NovaPublicacao.Anexo lido = null;
                String problema = null;
                try {
                    lido = foto ? lerFoto(resolvedor, uri, nome) : lerVideo(resolvedor, uri, nome);
                } catch (TamanhoExcedido excedido) {
                    problema = fragmento.getString(R.string.criar_anexo_grande, nome, (int) (excedido.limite / (1024 * 1024)));
                } catch (IOException | RuntimeException erro) {
                    problema = fragmento.getString(R.string.criar_anexo_ilegivel, nome);
                }
                NovaPublicacao.Anexo resultado = lido;
                String mensagem = problema;
                principal.post(() -> concluirLeitura(resultado, uri, mensagem));
            });
        }
    }

    private int pendentes;

    private void concluirLeitura(NovaPublicacao.Anexo anexo, Uri origem, String problema) {
        pendentes = Math.max(0, pendentes - 1);
        if (!fragmento.isAdded() || fragmento.getView() == null) {
            return;
        }
        if (anexo == null) {
            aviso(problema);
            return;
        }
        anexos.add(anexo);
        ItemAnexoNovoBinding item = ItemAnexoNovoBinding.inflate(fragmento.getLayoutInflater(), componentes.listaAnexos, false);
        item.textoNomeAnexo.setText(anexo.nome);
        if (anexo.ehImagem()) {
            item.miniatura.setImageURI(origem);
            item.campoDescricaoAnexo.setHint(R.string.criar_descricao_imagem);
        } else {
            item.miniatura.setImageResource(R.drawable.ic_vaga);
            item.campoDescricaoAnexo.setHint(R.string.criar_descricao_video);
        }
        View raiz = item.getRoot();
        itensDosAnexos.add(raiz);
        item.botaoRemoverAnexo.setOnClickListener(v -> remover(raiz));
        item.botaoRemoverAnexo.setContentDescription(
                fragmento.getString(R.string.criar_remover_anexo) + ": " + anexo.nome);
        componentes.listaAnexos.addView(raiz);
        aviso(fragmento.getString(R.string.criar_anexo_adicionado, anexo.nome));
        item.entradaDescricaoAnexo.requestFocus();
    }

    private void remover(View item) {
        int indice = itensDosAnexos.indexOf(item);
        if (indice < 0) {
            return;
        }
        anexos.remove(indice);
        itensDosAnexos.remove(indice);
        componentes.listaAnexos.removeView(item);
        aviso(fragmento.getString(R.string.criar_anexo_removido));
    }

    private void aviso(String texto) {
        componentes.avisoAnexo.setText(texto);
        componentes.avisoAnexo.setVisibility(texto == null || texto.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private static final class TamanhoExcedido extends IOException {
        final long limite;

        TamanhoExcedido(long limite) {
            super("Arquivo acima do limite");
            this.limite = limite;
        }
    }

    private static NovaPublicacao.Anexo lerFoto(ContentResolver resolvedor, Uri uri, String nome) throws IOException {
        // JPEG sempre: o servidor aceita PNG, JPEG e WebP, e a galeria pode entregar HEIC e outros.
        byte[] bytes = PreparadorImagem.prepararJpeg(resolvedor, uri, LADO_MAXIMO_FOTO);
        return new NovaPublicacao.Anexo(comExtensao(nome, ".jpg"), "image/jpeg", bytes);
    }

    private static NovaPublicacao.Anexo lerVideo(ContentResolver resolvedor, Uri uri, String nome) throws IOException {
        String tipo = resolvedor.getType(uri);
        if (tipo == null || !tipo.startsWith("video/")) {
            throw new IOException("Não é um vídeo");
        }
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        try (InputStream entrada = resolvedor.openInputStream(uri)) {
            if (entrada == null) {
                throw new IOException("Sem acesso ao vídeo");
            }
            byte[] bloco = new byte[64 * 1024];
            int lidos;
            while ((lidos = entrada.read(bloco)) != -1) {
                saida.write(bloco, 0, lidos);
                if (saida.size() > NovaPublicacao.LIMITE_VIDEO_BYTES) {
                    throw new TamanhoExcedido(NovaPublicacao.LIMITE_VIDEO_BYTES);
                }
            }
        }
        return new NovaPublicacao.Anexo(nome, tipo, saida.toByteArray());
    }

    static String comExtensao(String nome, String extensao) {
        int ponto = nome.lastIndexOf('.');
        String base = ponto > 0 ? nome.substring(0, ponto) : nome;
        return base + extensao;
    }

    private static String nomeDe(ContentResolver resolvedor, Uri uri) {
        try (Cursor cursor = resolvedor.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String nome = cursor.getString(0);
                if (nome != null && !nome.isEmpty()) {
                    return nome;
                }
            }
        } catch (RuntimeException ignorado) {
            // Sem nome: usa um genérico.
        }
        return "arquivo";
    }

    // ---------------------------------------------------------------------------------------------
    // Marcação de perfis com "@"

    private void aoDigitar() {
        EditText campo = componentes.entradaPublicacao;
        Editable texto = campo.getText();
        String atual = texto == null ? "" : texto.toString();
        // Quem apagou o "@Nome" perde a marcação.
        mencoes = TrechosDeTexto.mencoesPresentes(atual, mencoes);
        TrechosDeTexto.EmDigitacao digitando = TrechosDeTexto.mencaoEmDigitacao(atual, campo.getSelectionStart(), mencoes);
        if (buscaPendente != null) {
            principal.removeCallbacks(buscaPendente);
            buscaPendente = null;
        }
        if (digitando == null || digitando.termo.trim().isEmpty()) {
            esconderSugestoes();
            return;
        }
        String termo = digitando.termo.trim();
        int geracao = ++geracaoDaBusca;
        buscaPendente = () -> buscar(termo, digitando.inicio, geracao);
        principal.postDelayed(buscaPendente, ESPERA_DA_BUSCA_MS);
    }

    private void buscar(String termo, int inicioDoArroba, int geracao) {
        SessaoUsuario sessao = gerenciadorSessao.obter();
        repositorio.perfisParaMarcar(sessao, termo, new RetornoRepositorio<List<PerfilParaMarcar>>() {
            @Override
            public void aoConcluir(List<PerfilParaMarcar> perfis) {
                if (geracao != geracaoDaBusca || !fragmento.isAdded() || fragmento.getView() == null) {
                    return;
                }
                mostrarSugestoes(perfis, inicioDoArroba);
            }

            @Override
            public void aoFalhar(String mensagem) {
                esconderSugestoes();
            }
        });
    }

    private void mostrarSugestoes(List<PerfilParaMarcar> perfis, int inicioDoArroba) {
        ViewGroup lista = componentes.listaSugestoes;
        lista.removeAllViews();
        float densidade = fragmento.getResources().getDisplayMetrics().density;
        int quantas = 0;
        for (PerfilParaMarcar perfil : perfis) {
            if (jaMarcado(perfil.id)) {
                continue;
            }
            TextView linha = new TextView(fragmento.requireContext());
            String tipo = fragmento.getString("empresa".equals(perfil.tipoUsuario)
                    ? R.string.criar_perfil_empresa : R.string.criar_perfil_pessoa);
            String detalhe = perfil.detalhe == null || perfil.detalhe.isEmpty() ? tipo : tipo + " · " + perfil.detalhe;
            linha.setText(perfil.nome + "\n" + detalhe);
            linha.setMinHeight(Math.round(48 * densidade));
            linha.setPadding((int) (densidade * 12), (int) (densidade * 8), (int) (densidade * 12), (int) (densidade * 8));
            linha.setClickable(true);
            linha.setFocusable(true);
            linha.setContentDescription(fragmento.getString(R.string.criar_perfil_marcar, perfil.nome + ", " + detalhe));
            linha.setOnClickListener(v -> escolher(perfil, inicioDoArroba));
            lista.addView(linha);
            if (++quantas == 6) {
                break;
            }
        }
        lista.setVisibility(quantas > 0 ? View.VISIBLE : View.GONE);
    }

    private boolean jaMarcado(String usuarioId) {
        for (Mencao mencao : mencoes) {
            if (mencao.usuarioId.equals(usuarioId)) {
                return true;
            }
        }
        return false;
    }

    private void escolher(PerfilParaMarcar perfil, int inicioDoArroba) {
        EditText campo = componentes.entradaPublicacao;
        String atual = String.valueOf(campo.getText());
        int cursor = Math.min(campo.getSelectionStart(), atual.length());
        if (inicioDoArroba < 0 || inicioDoArroba > cursor) {
            return;
        }
        String novo = TrechosDeTexto.inserirMencao(atual, inicioDoArroba, cursor, perfil.nome);
        mencoes = TrechosDeTexto.adicionarMencao(mencoes, new Mencao(perfil.id, perfil.nome));
        int novoCursor = inicioDoArroba + 1 + perfil.nome.length() + 1;
        campo.setText(novo);
        campo.setSelection(Math.min(novoCursor, novo.length()));
        esconderSugestoes();
        campo.requestFocus();
    }

    private void esconderSugestoes() {
        componentes.listaSugestoes.removeAllViews();
        componentes.listaSugestoes.setVisibility(View.GONE);
    }
}
