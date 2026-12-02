import BuscaService from "../services/BuscaService.js";
import MencaoService from "../services/MencaoService.js";

/**
 * `GET /busca`: o parâmetro `tipo` escolhe entre o resumo de todas as categorias e uma categoria
 * paginada.
 */
class BuscaController {
    async listar(req, res, next) {
        try {
            const dados = await BuscaService.buscar(req.query, req.user);

            return res.status(200).json({ sucesso: true, ...dados });
        } catch (erro) {
            return next(erro);
        }
    }

    /** `GET /busca/mencoes?q=`: até 6 perfis para marcar com "@". */
    async mencoes(req, res, next) {
        try {
            const perfis = await MencaoService.sugerir(req.query.q, req.user);

            return res.status(200).json({ sucesso: true, perfis });
        } catch (erro) {
            return next(erro);
        }
    }
}

export default new BuscaController();
