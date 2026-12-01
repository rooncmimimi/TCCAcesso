import { beforeEach, describe, expect, it, vi } from "vitest";

/**
 * O painel da empresa visto pelo administrador: a lista de vagas e os números são da empresa que ele
 * escolheu, a edição de vaga alheia vai para a auditoria, e a conta de empresa continua vendo só o que
 * é dela. Banco simulado.
 */

const m = vi.hoisted(() => {
    const transacao = { commit: vi.fn(), rollback: vi.fn() };

    return {
        transacao,
        vagaFindByPk: vi.fn(),
        vagaFindAndCountAll: vi.fn(),
        empresaFindOne: vi.fn(),
        empresaFindByPk: vi.fn(),
        candidaturaFindAll: vi.fn(),
        auditar: vi.fn()
    };
});

vi.mock("../config/bancoDeDados.js", () => ({
    default: { transaction: vi.fn().mockResolvedValue(m.transacao), fn: vi.fn(), col: vi.fn(), define: vi.fn(() => ({})) }
}));
vi.mock("../models/index.js", () => ({
    Vaga: { findByPk: m.vagaFindByPk, findAndCountAll: m.vagaFindAndCountAll },
    Empresa: { findOne: m.empresaFindOne, findByPk: m.empresaFindByPk },
    Usuario: {},
    Candidatura: { findAll: m.candidaturaFindAll }
}));
vi.mock("./AdminAuditoriaService.js", () => ({ default: { registrar: m.auditar } }));

const { default: Servico } = await import("./VagaService.js");

const ADMIN = { id: "u-admin", tipoUsuario: "administrador" };
const EMPRESA_A = { id: "u-emp-a", tipoUsuario: "empresa" };
const CONTEXTO = { ip: "10.0.0.1", userAgent: "teste" };

const empresa = (id, usuarioId, statusAprovacao = "aprovada") => ({ id, usuarioId, statusAprovacao });

beforeEach(() => {
    vi.clearAllMocks();
    m.empresaFindOne.mockResolvedValue(empresa("emp-a", "u-emp-a"));
    m.empresaFindByPk.mockResolvedValue(empresa("emp-b", "u-emp-b"));
    m.vagaFindAndCountAll.mockResolvedValue({ rows: [{ id: "v1", toJSON: () => ({ id: "v1" }) }], count: 1 });
    m.candidaturaFindAll.mockResolvedValue([]);
});

describe("lista de vagas do painel", () => {
    it("o administrador vê as vagas da empresa que escolheu", async () => {
        await Servico.buscarPorEmpresaAutenticada(ADMIN, { empresaId: "emp-b" });

        expect(m.empresaFindByPk).toHaveBeenCalledWith("emp-b");
        expect(m.vagaFindAndCountAll.mock.calls[0][0].where).toMatchObject({ empresaId: "emp-b" });
    });

    it("sem dizer a empresa, é erro de requisição", async () => {
        await expect(Servico.buscarPorEmpresaAutenticada(ADMIN, {})).rejects.toMatchObject({ statusCode: 400 });
        expect(m.vagaFindAndCountAll).not.toHaveBeenCalled();
    });

    it("empresa que não está aprovada não tem painel de vagas", async () => {
        m.empresaFindByPk.mockResolvedValue(empresa("emp-b", "u-emp-b", "pendente"));

        await expect(Servico.buscarPorEmpresaAutenticada(ADMIN, { empresaId: "emp-b" })).rejects.toMatchObject({ statusCode: 400 });
    });

    it("a conta de empresa vê só as dela, mesmo mandando outro `empresaId`", async () => {
        await Servico.buscarPorEmpresaAutenticada(EMPRESA_A, { empresaId: "emp-b" });

        expect(m.empresaFindByPk).not.toHaveBeenCalled();
        expect(m.vagaFindAndCountAll.mock.calls[0][0].where).toMatchObject({ empresaId: "emp-a" });
    });
});

describe("editar a vaga", () => {
    const vaga = (usuarioId) => ({ id: "v1", titulo: "Auxiliar", acessibilidadeFisica: {}, empresa: empresa("emp-b", usuarioId), update: vi.fn() });

    it("o administrador edita a vaga de outra empresa, e só os NOMES dos campos vão para o log", async () => {
        m.vagaFindByPk.mockResolvedValue(vaga("u-emp-b"));

        await Servico.atualizar("v1", { titulo: "Título novo e longo", descricao: "Texto confidencial da vaga, bem longo." }, ADMIN, CONTEXTO);

        expect(m.auditar).toHaveBeenCalledTimes(1);
        expect(m.auditar.mock.calls[0][0]).toMatchObject({ administradorId: "u-admin", acao: "editar_vaga", entidadeId: "v1", ip: "10.0.0.1" });
        expect(m.auditar.mock.calls[0][0].metadados.campos).toEqual(expect.arrayContaining(["titulo", "descricao"]));
        expect(JSON.stringify(m.auditar.mock.calls[0][0])).not.toContain("confidencial");
    });

    it("a empresa dona edita sem rastro de moderação", async () => {
        m.vagaFindByPk.mockResolvedValue(vaga("u-emp-a"));

        await Servico.atualizar("v1", { titulo: "Título novo e longo" }, EMPRESA_A, CONTEXTO);

        expect(m.auditar).not.toHaveBeenCalled();
    });

    it("outra empresa continua barrada", async () => {
        m.vagaFindByPk.mockResolvedValue(vaga("u-emp-b"));

        await expect(Servico.atualizar("v1", { titulo: "Título novo e longo" }, EMPRESA_A, CONTEXTO)).rejects.toMatchObject({ statusCode: 403 });
        expect(m.auditar).not.toHaveBeenCalled();
    });
});
