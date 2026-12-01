import { beforeEach, describe, expect, it, vi } from "vitest";

/** Os números do painel da empresa: a conta de empresa vê os dela, o administrador vê os da empresa que escolheu. Banco simulado. */

const m = vi.hoisted(() => ({
    empresaFindOne: vi.fn(),
    empresaFindByPk: vi.fn(),
    vagaFindAll: vi.fn(),
    candidaturaCount: vi.fn(),
    postagemCount: vi.fn(),
    seguidaCount: vi.fn()
}));

vi.mock("../config/bancoDeDados.js", () => ({ default: { fn: vi.fn(), col: vi.fn() } }));
vi.mock("../models/index.js", () => ({
    Usuario: {},
    Candidato: {},
    Empresa: { findOne: m.empresaFindOne, findByPk: m.empresaFindByPk },
    Vaga: { findAll: m.vagaFindAll },
    Candidatura: { count: m.candidaturaCount },
    Postagem: { count: m.postagemCount },
    UsuarioSeguido: {},
    EmpresaSeguida: { count: m.seguidaCount },
    FavoritoVaga: {}
}));

const { default: Servico } = await import("./DashboardService.js");

const ADMIN = { id: "u-admin", tipoUsuario: "administrador" };
const EMPRESA_A = { id: "u-emp-a", tipoUsuario: "empresa" };

beforeEach(() => {
    vi.clearAllMocks();
    m.empresaFindOne.mockResolvedValue({ id: "emp-a", usuarioId: "u-emp-a", statusAprovacao: "aprovada" });
    m.empresaFindByPk.mockResolvedValue({ id: "emp-b", usuarioId: "u-emp-b", statusAprovacao: "aprovada" });
    m.vagaFindAll.mockResolvedValue([{ id: "v1", status: "aberta" }, { id: "v2", status: "encerrada" }]);
    m.candidaturaCount.mockResolvedValue(4);
    m.postagemCount.mockResolvedValue(2);
    m.seguidaCount.mockResolvedValue(7);
});

describe("painel da empresa", () => {
    it("o administrador vê os números da empresa que escolheu", async () => {
        const r = await Servico.empresa(ADMIN, "emp-b");

        expect(m.empresaFindByPk).toHaveBeenCalledWith("emp-b");
        expect(m.vagaFindAll.mock.calls[0][0].where).toEqual({ empresaId: "emp-b" });
        expect(m.postagemCount.mock.calls[0][0].where).toMatchObject({ usuarioId: "u-emp-b" });
        expect(r).toMatchObject({ vagas: 2, vagasAbertas: 1, candidaturas: 4, seguidores: 7 });
    });

    it("sem dizer a empresa, é erro de requisição; empresa inexistente, 404", async () => {
        await expect(Servico.empresa(ADMIN, undefined)).rejects.toMatchObject({ statusCode: 400 });

        m.empresaFindByPk.mockResolvedValue(null);
        await expect(Servico.empresa(ADMIN, "nao-existe")).rejects.toMatchObject({ statusCode: 404 });
    });

    it("a conta de empresa vê os próprios números, mesmo mandando outro `empresaId`", async () => {
        await Servico.empresa(EMPRESA_A, "emp-b");

        expect(m.empresaFindByPk).not.toHaveBeenCalled();
        expect(m.vagaFindAll.mock.calls[0][0].where).toEqual({ empresaId: "emp-a" });
    });
});
