import { beforeEach, describe, expect, it, vi } from "vitest";

/**
 * O logotipo da empresa é também a foto da conta dela: o cabeçalho, o feed, os comentários e a busca
 * mostram a foto da CONTA. Os dois são gravados juntos, na mesma transação. Banco simulado.
 */

const m = vi.hoisted(() => {
    const transacao = { commit: vi.fn(), rollback: vi.fn() };

    return { transacao, empresaFindByPk: vi.fn(), usuarioUpdate: vi.fn() };
});

vi.mock("../config/bancoDeDados.js", () => ({
    default: { transaction: vi.fn().mockResolvedValue(m.transacao), fn: vi.fn(), col: vi.fn() }
}));
vi.mock("../models/index.js", () => ({
    Empresa: { findByPk: m.empresaFindByPk },
    Usuario: { update: m.usuarioUpdate },
    Vaga: {}
}));
vi.mock("./BloqueioService.js", () => ({ default: {} }));
vi.mock("./AdminAuditoriaService.js", () => ({ default: { registrar: vi.fn() } }));

const { default: Servico } = await import("./EmpresaService.js");

const DONA = { id: "u-emp", tipoUsuario: "empresa" };

function empresa(extra = {}) {
    const dados = { logo: "empresas/e1/novo.jpg", ...extra };

    return {
        id: "e1",
        usuarioId: "u-emp",
        statusAprovacao: "aprovada",
        update: vi.fn().mockImplementation(async (campos) => Object.assign(dados, campos)),
        getDataValue: (campo) => dados[campo]
    };
}

beforeEach(() => {
    vi.clearAllMocks();
    m.empresaFindByPk.mockResolvedValue(empresa());
});

describe("logotipo da empresa", () => {
    it("trocar o logotipo grava o mesmo valor como foto da conta, na mesma transação", async () => {
        await Servico.atualizar("e1", { logo: "empresas/e1/novo.jpg" }, DONA);

        expect(m.usuarioUpdate).toHaveBeenCalledWith(
            { fotoPerfil: "empresas/e1/novo.jpg" },
            { where: { id: "u-emp" }, transaction: m.transacao }
        );
        expect(m.transacao.commit).toHaveBeenCalled();
    });

    it("tirar o logotipo tira também a foto da conta", async () => {
        m.empresaFindByPk.mockResolvedValue(empresa({ logo: null }));

        await Servico.atualizar("e1", { logo: null }, DONA);

        expect(m.usuarioUpdate.mock.calls[0][0]).toEqual({ fotoPerfil: null });
    });

    it("editar outro campo não mexe na foto da conta", async () => {
        await Servico.atualizar("e1", { descricao: "Somos uma padaria." }, DONA);

        expect(m.usuarioUpdate).not.toHaveBeenCalled();
    });

    it("se a foto da conta falhar, o logotipo também não vale (desfaz tudo)", async () => {
        m.usuarioUpdate.mockRejectedValue(new Error("falhou"));

        await expect(Servico.atualizar("e1", { logo: "empresas/e1/novo.jpg" }, DONA)).rejects.toThrow("falhou");

        expect(m.transacao.rollback).toHaveBeenCalled();
        expect(m.transacao.commit).not.toHaveBeenCalled();
    });

    it("outra empresa não troca o logotipo alheio", async () => {
        await expect(Servico.atualizar("e1", { logo: "x.jpg" }, { id: "u-outra", tipoUsuario: "empresa" })).rejects.toMatchObject({ statusCode: 403 });

        expect(m.usuarioUpdate).not.toHaveBeenCalled();
    });
});
