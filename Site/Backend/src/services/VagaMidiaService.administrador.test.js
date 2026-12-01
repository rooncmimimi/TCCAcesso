import { beforeEach, describe, expect, it, vi } from "vitest";

/**
 * O administrador cuidando do vídeo em Libras da vaga de uma empresa: pode, e fica na auditoria.
 * A empresa dona continua cuidando do próprio vídeo sem deixar rastro de moderação. Banco simulado.
 */

const m = vi.hoisted(() => ({
    midiaFindOne: vi.fn(),
    midiaCreate: vi.fn(),
    buscarVagaComEmpresa: vi.fn(),
    removerArquivoFisico: vi.fn(),
    gerarUrlAssinada: vi.fn(),
    auditar: vi.fn()
}));

vi.mock("../models/index.js", () => ({ VagaMidia: { findOne: m.midiaFindOne, create: m.midiaCreate } }));
vi.mock("./VagaService.js", () => ({ default: { buscarVagaComEmpresa: m.buscarVagaComEmpresa, buscarPorId: vi.fn() } }));
vi.mock("./ArmazenamentoService.js", () => ({ default: { removerArquivoFisico: m.removerArquivoFisico } }));
vi.mock("./AdminAuditoriaService.js", () => ({ default: { registrar: m.auditar } }));
vi.mock("../utils/supabaseStorage.js", () => ({ gerarUrlAssinada: m.gerarUrlAssinada }));
vi.mock("../middlewares/uploadMiddleware.js", () => ({
    urlPublica: (arquivo) => arquivo?.url ?? `/uploads/${arquivo?.filename}`,
    LIMITE_LEGENDA_BYTES: 256 * 1024
}));

const { default: Servico } = await import("./VagaMidiaService.js");

const ADMIN = { id: "u-admin", tipoUsuario: "administrador" };
const EMPRESA = { id: "u-emp", tipoUsuario: "empresa" };
const CONTEXTO = { ip: "10.0.0.1", userAgent: "teste" };
const TRANSCRICAO = "Olá! Esta vaga é para assistente administrativo, de segunda a sexta.";
const VIDEO = { url: "vagas/u-admin/novo.mp4", mimetype: "video/mp4" };
const VTT = "WEBVTT\n\n00:00.000 --> 00:02.000\nOlá!\n";

const midia = (extra = {}) => ({
    id: "md1", vagaId: "v1", videoCaminho: "vagas/u-emp/antigo.mp4", videoTipoMime: "video/mp4", legendaVtt: null, transcricao: TRANSCRICAO, descricao: null,
    update: vi.fn().mockImplementation(async function (v) { Object.assign(this, v); return this; }),
    destroy: vi.fn(),
    ...extra
});

beforeEach(() => {
    vi.clearAllMocks();
    m.buscarVagaComEmpresa.mockResolvedValue({ id: "v1", titulo: "Auxiliar", empresa: { id: "emp-1", usuarioId: "u-emp", statusAprovacao: "aprovada" } });
    m.midiaFindOne.mockResolvedValue(null);
    m.midiaCreate.mockImplementation(async (v) => ({ id: "md1", ...v }));
    m.gerarUrlAssinada.mockResolvedValue({ url: "https://assinada/video", expiraEm: "2026-11-05T00:00:00Z" });
    m.removerArquivoFisico.mockResolvedValue(true);
});

describe("o administrador no vídeo da vaga", () => {
    it("envia o vídeo da vaga de uma empresa, e isso vai para a auditoria", async () => {
        await Servico.salvarVideo("v1", VIDEO, { transcricao: TRANSCRICAO }, ADMIN, CONTEXTO);

        expect(m.midiaCreate).toHaveBeenCalled();
        expect(m.auditar).toHaveBeenCalledTimes(1);
        expect(m.auditar.mock.calls[0][0]).toMatchObject({
            administradorId: "u-admin",
            acao: "enviar_video_vaga",
            entidadeTipo: "vaga",
            entidadeId: "v1",
            metadados: { empresaId: "emp-1" },
            ip: "10.0.0.1",
            userAgent: "teste"
        });
    });

    it("não copia a transcrição para o log", async () => {
        await Servico.salvarVideo("v1", VIDEO, { transcricao: TRANSCRICAO }, ADMIN, CONTEXTO);

        expect(JSON.stringify(m.auditar.mock.calls[0][0])).not.toContain("assistente administrativo");
    });

    it("troca a legenda, tira a legenda e remove o vídeo, cada um com a sua ação no log", async () => {
        m.midiaFindOne.mockResolvedValue(midia());

        await Servico.salvarLegenda("v1", { buffer: Buffer.from(VTT, "utf8") }, ADMIN, CONTEXTO);
        await Servico.removerLegenda("v1", ADMIN, CONTEXTO);
        await Servico.atualizarTextos("v1", { transcricao: TRANSCRICAO, descricao: "Nova" }, ADMIN, CONTEXTO);
        await Servico.remover("v1", ADMIN, CONTEXTO);

        expect(m.auditar.mock.calls.map(([r]) => r.acao)).toEqual(["atualizar_video_vaga", "atualizar_video_vaga", "atualizar_video_vaga", "remover_video_vaga"]);
    });

    it("empresa que ainda não foi aprovada não recebe vídeo nem pelo administrador? O administrador modera: passa, mas fica registrado", async () => {
        m.buscarVagaComEmpresa.mockResolvedValue({ id: "v1", titulo: "Auxiliar", empresa: { id: "emp-1", usuarioId: "u-emp", statusAprovacao: "suspensa" } });

        await Servico.salvarVideo("v1", VIDEO, { transcricao: TRANSCRICAO }, ADMIN, CONTEXTO);

        expect(m.auditar).toHaveBeenCalledTimes(1);
    });
});

describe("a empresa dona continua igual", () => {
    it("envia o próprio vídeo sem entrar na auditoria de moderação", async () => {
        await Servico.salvarVideo("v1", { ...VIDEO, url: "vagas/u-emp/novo.mp4" }, { transcricao: TRANSCRICAO }, EMPRESA, CONTEXTO);

        expect(m.midiaCreate).toHaveBeenCalled();
        expect(m.auditar).not.toHaveBeenCalled();
    });

    it("outra empresa continua barrada", async () => {
        await expect(Servico.salvarVideo("v1", VIDEO, { transcricao: TRANSCRICAO }, { id: "u-outra", tipoUsuario: "empresa" }, CONTEXTO)).rejects.toMatchObject({ statusCode: 403 });

        expect(m.auditar).not.toHaveBeenCalled();
    });
});
