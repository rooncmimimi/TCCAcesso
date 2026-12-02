import { Op, fn, col, where as sqlWhere } from "sequelize";

import { Usuario, Empresa, Candidato } from "../models/index.js";
import BloqueioService from "./BloqueioService.js";
import NotificacaoService from "./NotificacaoService.js";

/** Quantos perfis uma publicação ou um comentário pode marcar. */
export const MAXIMO_DE_MENCOES = 10;

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

function semAcentos(texto) {
    return String(texto).normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase();
}

/**
 * Marcar perfis ("@Nome") em publicações e comentários.
 *
 * O texto continua puro, com "@Nome" escrito normalmente. A lista `mencoes` (`[{ usuarioId, nome }]`)
 * diz QUAIS "@Nome" do texto são links. Quem decide o que vale é o servidor: o cliente só sugere.
 */
class MencaoService {
    /**
     * Sugestões para quem digita "@abc": contas ativas que o solicitante pode ver (sem bloqueio nos
     * dois sentidos, sem administrador, empresa só se aprovada). Devolve só campos públicos.
     */
    async sugerir(termo, solicitante, limite = 6) {
        const texto = String(termo || "").trim().slice(0, 60);

        if (!texto) {
            return [];
        }

        const bloqueados = await BloqueioService.idsRelacionados(solicitante.id);

        const usuarios = await Usuario.findAll({
            where: {
                ativo: true,
                bloqueado: false,
                tipoUsuario: { [Op.ne]: "administrador" },
                id: { [Op.notIn]: [solicitante.id, ...bloqueados] },
                [Op.and]: [
                    sqlWhere(fn("acesso_normalizar", col("Usuario.nome")), {
                        [Op.like]: `%${semAcentos(texto)}%`
                    })
                ]
            },
            attributes: ["id", "nome", "fotoPerfil", "tipoUsuario"],
            include: [
                {
                    model: Empresa,
                    as: "empresa",
                    required: false,
                    attributes: ["statusAprovacao", "setor"]
                },
                {
                    model: Candidato,
                    as: "candidato",
                    required: false,
                    attributes: ["tituloProfissional"]
                }
            ],
            order: [["nome", "ASC"]],
            limit: limite * 4
        });

        const normalizado = semAcentos(texto);
        // Quem começa com o termo vem antes de quem só o contém no meio (a ordem alfabética se mantém).
        const comecaCom = (u) => (semAcentos(u.nome).startsWith(normalizado) ? 0 : 1);

        return usuarios
            .filter((u) => u.tipoUsuario !== "empresa" || u.empresa?.statusAprovacao === "aprovada")
            .sort((a, b) => comecaCom(a) - comecaCom(b))
            .slice(0, limite)
            .map((u) => ({
                id: u.id,
                nome: u.nome,
                fotoPerfil: u.fotoPerfil,
                tipoUsuario: u.tipoUsuario,
                detalhe: u.empresa?.setor ?? u.candidato?.tituloProfissional ?? null
            }));
    }

    /**
     * Confere o que o cliente mandou e devolve só as marcações válidas, com o nome gravado no banco:
     * o perfil existe, está ativo, o solicitante pode vê-lo e o "@Nome" está mesmo no texto.
     * Aceita a lista como array ou como JSON (o formulário de publicação é multipart).
     */
    async sanear(texto, brutas, solicitante) {
        let lista = brutas;

        if (typeof lista === "string") {
            try {
                lista = JSON.parse(lista);
            } catch {
                return [];
            }
        }

        if (!Array.isArray(lista) || lista.length === 0) {
            return [];
        }

        const ids = [
            ...new Set(
                lista
                    .map((item) => (item && typeof item.usuarioId === "string" ? item.usuarioId : null))
                    .filter((id) => id && UUID.test(id))
            )
        ].slice(0, MAXIMO_DE_MENCOES);

        if (ids.length === 0) {
            return [];
        }

        const bloqueados = new Set(
            solicitante ? await BloqueioService.idsRelacionados(solicitante.id) : []
        );

        const usuarios = await Usuario.findAll({
            where: {
                id: { [Op.in]: ids },
                ativo: true,
                bloqueado: false,
                tipoUsuario: { [Op.ne]: "administrador" }
            },
            attributes: ["id", "nome"]
        });

        const conteudo = String(texto || "");

        return usuarios
            .filter((u) => !bloqueados.has(u.id) && conteudo.includes(`@${u.nome}`))
            .map((u) => ({ usuarioId: u.id, nome: u.nome }));
    }

    /** Avisa quem foi marcado, uma vez cada, sem avisar o próprio autor nem quem já recebeu outro aviso. */
    async notificar({ mencoes, solicitante, postagemId, em, jaNotificados = [] }) {
        const avisados = new Set([String(solicitante.id), ...jaNotificados.map(String)]);

        for (const mencao of mencoes) {
            if (avisados.has(String(mencao.usuarioId))) continue;
            avisados.add(String(mencao.usuarioId));

            await NotificacaoService.criar({
                usuarioId: mencao.usuarioId,
                tipo: "feed",
                titulo: em === "comentario" ? "Você foi marcado em um comentário" : "Você foi marcado em uma publicação",
                descricao:
                    em === "comentario"
                        ? `${solicitante.nome} marcou você em um comentário.`
                        : `${solicitante.nome} marcou você em uma publicação.`,
                subtipo: em === "comentario" ? "mencao_comentario" : "mencao_postagem",
                entidadeTipo: "postagem",
                entidadeId: postagemId,
                atorId: solicitante.id
            });
        }
    }
}

export default new MencaoService();
