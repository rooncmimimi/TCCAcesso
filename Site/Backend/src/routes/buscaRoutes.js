import { Router } from "express";

import BuscaController from "../controllers/BuscaController.js";
import autenticacaoMiddleware from "../middlewares/autenticacaoMiddleware.js";

const router = Router();

router.get("/", autenticacaoMiddleware, BuscaController.listar);

// Sugestões de perfis para quem digita "@" numa publicação ou comentário.
router.get("/mencoes", autenticacaoMiddleware, BuscaController.mencoes);

export default router;
