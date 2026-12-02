package com.acesso.app.viewmodels;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.acesso.app.modelos.DadosCadastroEmpresa;
import com.acesso.app.modelos.DadosCadastroPessoa;
import com.acesso.app.viewmodels.ViewModelCadastro.Campos;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;

/** Dados fictícios: CPF e CNPJ abaixo são números de exemplo válidos só pelo dígito verificador. */
public class ViewModelCadastroTeste {

    private static final LocalDate HOJE = LocalDate.of(2026, 10, 9);

    private static ViewModelCadastro.FormularioPessoa pessoaValida() {
        ViewModelCadastro.FormularioPessoa formulario = new ViewModelCadastro.FormularioPessoa();
        formulario.nome = "  Joana Exemplo ";
        formulario.email = " Joana@Acesso.Test ";
        formulario.senha = "Acesso@2026";
        formulario.confirmacaoSenha = "Acesso@2026";
        formulario.telefone = "(11) 98765-4321";
        formulario.cpf = "529.982.247-25";
        formulario.cidade = " São Paulo ";
        formulario.estado = " sp ";
        formulario.dataNascimento = "25/09/1970";
        formulario.aceitouTermos = true;
        return formulario;
    }

    private static ViewModelCadastro.FormularioEmpresa empresaValida() {
        ViewModelCadastro.FormularioEmpresa formulario = new ViewModelCadastro.FormularioEmpresa();
        formulario.nome = "Carlos Responsável";
        formulario.razaoSocial = "Empresa Exemplo Ltda";
        formulario.nomeFantasia = "";
        formulario.cnpj = "11.222.333/0001-81";
        formulario.email = "rh@empresa.test";
        formulario.telefone = "";
        formulario.cidade = "Campinas";
        formulario.estado = "sp";
        formulario.endereco = "";
        formulario.cep = "13010-000";
        formulario.setor = "Tecnologia";
        formulario.porte = "pequena";
        formulario.site = "https://empresa.test";
        formulario.descricao = "";
        formulario.senha = "Acesso@2026";
        formulario.confirmacaoSenha = "Acesso@2026";
        formulario.aceitouTermos = true;
        return formulario;
    }

    @Test
    public void pessoaValidaNaoTemErros() {
        assertTrue(ViewModelCadastro.validarPessoa(pessoaValida(), HOJE).isEmpty());
    }

    @Test
    public void pessoaComProblemasApontaCadaCampoNaOrdemDaTela() {
        ViewModelCadastro.FormularioPessoa formulario = pessoaValida();
        formulario.nome = "Joana";
        formulario.cpf = "111.111.111-11";
        formulario.senha = "fraca";
        formulario.aceitouTermos = false;
        Map<String, String> erros = ViewModelCadastro.validarPessoa(formulario, HOJE);

        assertEquals(Arrays.asList(Campos.NOME, Campos.CPF, Campos.SENHA, Campos.CONFIRMACAO_SENHA, Campos.TERMOS),
                new ArrayList<>(erros.keySet()));
    }

    @Test
    public void confirmacaoVaziaNaoBarraOCadastro() {
        ViewModelCadastro.FormularioPessoa pessoa = pessoaValida();
        pessoa.confirmacaoSenha = "";
        assertTrue(ViewModelCadastro.validarPessoa(pessoa, HOJE).isEmpty());

        ViewModelCadastro.FormularioEmpresa empresa = empresaValida();
        empresa.confirmacaoSenha = "";
        assertTrue(ViewModelCadastro.validarEmpresa(empresa).isEmpty());
    }

    @Test
    public void confirmacaoDiferenteContinuaApontada() {
        ViewModelCadastro.FormularioPessoa pessoa = pessoaValida();
        pessoa.confirmacaoSenha = "Outra@2026";
        assertEquals(Arrays.asList(Campos.CONFIRMACAO_SENHA),
                new ArrayList<>(ViewModelCadastro.validarPessoa(pessoa, HOJE).keySet()));
    }

    @Test
    public void dadosDaPessoaSaemLimposParaOServidor() {
        DadosCadastroPessoa dados = ViewModelCadastro.montarDadosPessoa(pessoaValida());
        assertEquals("Joana Exemplo", dados.nome);
        assertEquals("joana@acesso.test", dados.email);
        assertEquals("11987654321", dados.telefone);
        assertEquals("52998224725", dados.cpf);
        assertEquals("São Paulo", dados.cidade);
        assertEquals("SP", dados.estado);
        assertEquals("1970-09-25", dados.dataNascimentoIso);
    }

    /**
     * O erro que o servidor dá em "termosVersao" aparece na caixa de aceite; e um erro de campo que a tela não
     * tem vira a mensagem do aviso, em vez de "Confira os campos destacados" sem nada destacado.
     */
    @Test
    public void erroDoServidorSemCampoNaTelaViraMensagemELogoTermosVersaoVaiParaACaixa() {
        java.util.Map<String, String> servidor = new java.util.LinkedHashMap<>();
        servidor.put("termosVersao", "Aceite os Termos.");
        servidor.put("campoQueATelaNaoTem", "Algo que o servidor recusou.");
        servidor.put("email", "E-mail já cadastrado.");

        java.util.Map<String, String> noFormulario = ViewModelCadastro.errosDoServidorNosCampos(servidor);

        assertEquals("Aceite os Termos.", noFormulario.get(Campos.TERMOS));
        assertEquals("E-mail já cadastrado.", noFormulario.get(Campos.EMAIL));
        assertEquals("Algo que o servidor recusou.",
                ViewModelCadastro.mensagemQuandoHaErroSemCampo(noFormulario, "Confira os campos destacados."));

        java.util.Map<String, String> soCampos = new java.util.LinkedHashMap<>();
        soCampos.put("email", "E-mail já cadastrado.");
        assertEquals("Confira os campos destacados.",
                ViewModelCadastro.mensagemQuandoHaErroSemCampo(soCampos, "Confira os campos destacados."));
    }

    /** A versão dos termos que o app mostrou vai junto do aceite; sem aceite, não vai versão nenhuma. */
    @Test
    public void aVersaoDosTermosVaiSoQuandoAPessoaAceitou() {
        assertEquals(com.acesso.app.BuildConfig.VERSAO_TERMOS, ViewModelCadastro.montarDadosPessoa(pessoaValida()).termosVersao);
        assertEquals(com.acesso.app.BuildConfig.VERSAO_TERMOS, ViewModelCadastro.montarDadosEmpresa(empresaValida()).termosVersao);

        ViewModelCadastro.FormularioPessoa semAceite = pessoaValida();
        semAceite.aceitouTermos = false;
        assertNull(ViewModelCadastro.montarDadosPessoa(semAceite).termosVersao);
    }

    /** A API recusa o cadastro de pessoa sem estes campos, então o app não deixa enviar vazio. */
    @Test
    public void pessoaSemOsCamposObrigatoriosDaApiNaoPodeEnviar() {
        ViewModelCadastro.FormularioPessoa formulario = pessoaValida();
        formulario.telefone = "";
        formulario.cpf = " ";
        formulario.cidade = "";
        formulario.estado = "";
        formulario.dataNascimento = "";
        Map<String, String> erros = ViewModelCadastro.validarPessoa(formulario, HOJE);

        assertEquals(Arrays.asList(Campos.TELEFONE, Campos.CPF, Campos.CIDADE, Campos.ESTADO, Campos.DATA_NASCIMENTO),
                new ArrayList<>(erros.keySet()));
    }

    @Test
    public void estadoInvalidoDaPessoaEApontado() {
        ViewModelCadastro.FormularioPessoa formulario = pessoaValida();
        formulario.estado = "XX";
        assertTrue(ViewModelCadastro.validarPessoa(formulario, HOJE).containsKey(Campos.ESTADO));
    }

    /** Telefone continua opcional no cadastro de empresa (a API só o exige da pessoa). */
    @Test
    public void telefoneDaEmpresaContinuaOpcional() {
        ViewModelCadastro.FormularioEmpresa formulario = empresaValida();
        formulario.telefone = "";
        assertFalse(ViewModelCadastro.validarEmpresa(formulario).containsKey(Campos.TELEFONE));
    }

    @Test
    public void empresaValidaNaoTemErros() {
        assertTrue(ViewModelCadastro.validarEmpresa(empresaValida()).isEmpty());
    }

    @Test
    public void empresaSemCnpjERazaoSocial() {
        ViewModelCadastro.FormularioEmpresa formulario = empresaValida();
        formulario.cnpj = "";
        formulario.razaoSocial = "AB";
        formulario.estado = "XX";
        Map<String, String> erros = ViewModelCadastro.validarEmpresa(formulario);
        assertTrue(erros.containsKey(Campos.CNPJ));
        assertTrue(erros.containsKey(Campos.RAZAO_SOCIAL));
        assertTrue(erros.containsKey(Campos.ESTADO));
        assertFalse(erros.containsKey(Campos.SITE));
    }

    @Test
    public void dadosDaEmpresaNoFormatoDaApi() {
        DadosCadastroEmpresa dados = ViewModelCadastro.montarDadosEmpresa(empresaValida());
        assertEquals("11222333000181", dados.cnpj);
        assertEquals("SP", dados.estado);
        assertEquals("13010000", dados.cep);
        assertEquals("pequena", dados.porte);
        assertEquals("rh@empresa.test", dados.email);
        assertNull(dados.nomeFantasia);
        assertNull(dados.telefone);
        assertNull(dados.endereco);
        assertNull(dados.descricao);
    }
}
