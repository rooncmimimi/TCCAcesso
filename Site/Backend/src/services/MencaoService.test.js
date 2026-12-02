import { beforeEach, describe, expect, it, vi } from "vitest";
import { Op } from "sequelize";

/**
 * Marcar perfis com "@Nome": o servidor decide o que vale. O cliente só sugere a lista; ela é
 * conferida contra o banco (perfil ativo, sem bloqueio, administrador nunca) e contra o texto.
 * Banco simulado.
 */

const m = vi.hoisted(() => ({
    usuarioFindAll: vi.fn(),
    idsRelacionados: vi.fn(),
    criarNotificacao: vi.fn()
}));

vi.mock("sequelize", async (original) => ({
    ...(await original()),
    fn: vi.fn(),
    col: vi.fn(),
    where: vi.fn()
}));
vi.mock("../models/index.js", () => ({
    Usuario: { findAll: m.usuarioFindAll },
    Empresa: {},
    Candidato: {}
}));
vi.mock("./BloqueioService.js", () => ({ default: { idsRelacionados: m.idsRelacionados } }));
vi.mock("./NotificacaoService.js", () => ({ default: { criar: m.criarNotificacao } }));

const { default: Servico, MAXIMO_DE_MENCOES } = await import("./MencaoService.js");

const AUTOR = { id: "11111111-1111-4111-8111-111111111111", nome: "Ana" };
const CARREFOUR = "22222222-2222-4222-8222-222222222222";
const OUTRO = "33333333-3333-4333-8333-333333333333";

beforeEach(() => {
    vi.clearAllMocks();
    m.idsRelacionados.mockResolvedValue([]);
    m.criarNotificacao.mockResolvedValue(undefined);
});

describe("MencaoService.sanear", () => {
    it("mantém a marcação cujo @Nome está no texto e usa o nome gravado no banco", async () => {
        m.usuarioFindAll.mockResolvedValue([{ id: CARREFOUR, nome: "Grupo Carrefour Brasil" }]);

        const r = await Servico.sanear(
            "Parabéns, @Grupo Carrefour Brasil!",
            [{ usuarioId: CARREFOUR, nome: "qualquer coisa que o cliente mandou" }],
            AUTOR
        );

        expect(r).toEqual([{ usuarioId: CARREFOUR, nome: "Grupo Carrefour Brasil" }]);
    });

    it("descarta a marcação cujo @Nome não está mais no texto", async () => {
        m.usuarioFindAll.mockResolvedValue([{ id: CARREFOUR, nome: "Grupo Carrefour Brasil" }]);

        expect(await Servico.sanear("Parabéns, Grupo Carrefour Brasil!", [{ usuarioId: CARREFOUR }], AUTOR)).toEqual([]);
    });

    it("aceita a lista como JSON (formulário multipart)", async () => {
        m.usuarioFindAll.mockResolvedValue([{ id: CARREFOUR, nome: "Atacadão" }]);

        const r = await Servico.sanear("Oi @Atacadão", JSON.stringify([{ usuarioId: CARREFOUR }]), AUTOR);

        expect(r).toEqual([{ usuarioId: CARREFOUR, nome: "Atacadão" }]);
    });

    it("ignora JSON quebrado, lista vazia e ids que não são UUID sem consultar o banco", async () => {
        expect(await Servico.sanear("@x", "{quebrado", AUTOR)).toEqual([]);
        expect(await Servico.sanear("@x", [], AUTOR)).toEqual([]);
        expect(await Servico.sanear("@x", [{ usuarioId: "1; DROP TABLE usuarios" }], AUTOR)).toEqual([]);
        expect(m.usuarioFindAll).not.toHaveBeenCalled();
    });

    it("não marca quem tem bloqueio com o autor, nos dois sentidos", async () => {
        m.idsRelacionados.mockResolvedValue([OUTRO]);
        m.usuarioFindAll.mockResolvedValue([{ id: OUTRO, nome: "Beto" }]);

        expect(await Servico.sanear("Oi @Beto", [{ usuarioId: OUTRO }], AUTOR)).toEqual([]);
    });

    it("pede ao banco só contas ativas, não bloqueadas e que não sejam administrador", async () => {
        m.usuarioFindAll.mockResolvedValue([]);

        await Servico.sanear("Oi @Beto", [{ usuarioId: OUTRO }], AUTOR);

        const { where } = m.usuarioFindAll.mock.calls[0][0];

        expect(where.ativo).toBe(true);
        expect(where.bloqueado).toBe(false);
        expect(where.tipoUsuario[Op.ne]).toBe("administrador");
    });

    it("consulta no máximo o limite de perfis por publicação, sem repetir", async () => {
        m.usuarioFindAll.mockResolvedValue([]);
        const muitos = Array.from({ length: 30 }, (_, i) => ({
            usuarioId: `00000000-0000-4000-8000-${String(i).padStart(12, "0")}`
        }));

        await Servico.sanear("@x", [...muitos, ...muitos], AUTOR);

        const ids = m.usuarioFindAll.mock.calls[0][0].where.id[Op.in];

        expect(ids).toHaveLength(MAXIMO_DE_MENCOES);
    });
});

describe("MencaoService.notificar", () => {
    it("avisa cada pessoa uma vez, nunca o autor nem quem já foi avisado", async () => {
        await Servico.notificar({
            mencoes: [
                { usuarioId: AUTOR.id, nome: "Ana" },
                { usuarioId: CARREFOUR, nome: "Grupo Carrefour Brasil" },
                { usuarioId: CARREFOUR, nome: "Grupo Carrefour Brasil" },
                { usuarioId: OUTRO, nome: "Beto" }
            ],
            solicitante: AUTOR,
            postagemId: "p1",
            em: "postagem",
            jaNotificados: [OUTRO]
        });

        expect(m.criarNotificacao).toHaveBeenCalledTimes(1);
        expect(m.criarNotificacao).toHaveBeenCalledWith(
            expect.objectContaining({
                usuarioId: CARREFOUR,
                subtipo: "mencao_postagem",
                entidadeTipo: "postagem",
                entidadeId: "p1",
                atorId: AUTOR.id
            })
        );
    });

    it("usa o subtipo de comentário quando a marcação é num comentário", async () => {
        await Servico.notificar({ mencoes: [{ usuarioId: CARREFOUR, nome: "X" }], solicitante: AUTOR, postagemId: "p1", em: "comentario" });

        expect(m.criarNotificacao.mock.calls[0][0].subtipo).toBe("mencao_comentario");
    });
});

describe("MencaoService.sugerir", () => {
    it("não consulta o banco com termo vazio", async () => {
        expect(await Servico.sugerir("  ", AUTOR)).toEqual([]);
        expect(m.usuarioFindAll).not.toHaveBeenCalled();
    });

    it("tira empresa ainda não aprovada, põe quem começa com o termo primeiro e devolve só campos públicos", async () => {
        m.usuarioFindAll.mockResolvedValue([
            { id: "a", nome: "Casa do Carrefour", fotoPerfil: null, tipoUsuario: "candidato", candidato: { tituloProfissional: "Analista" } },
            { id: "b", nome: "Carrefour Pendente", fotoPerfil: null, tipoUsuario: "empresa", empresa: { statusAprovacao: "pendente", setor: "Varejo" } },
            { id: "c", nome: "Carrefour Brasil", fotoPerfil: "x.png", tipoUsuario: "empresa", empresa: { statusAprovacao: "aprovada", setor: "Varejo" } }
        ]);

        const r = await Servico.sugerir("carrefour", AUTOR);

        expect(r.map((p) => p.id)).toEqual(["c", "a"]);
        expect(r[0]).toEqual({ id: "c", nome: "Carrefour Brasil", fotoPerfil: "x.png", tipoUsuario: "empresa", detalhe: "Varejo" });
    });
});
